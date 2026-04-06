package com.shichengheng.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shichengheng.system.dto.*;
import com.shichengheng.system.entity.Account;
import com.shichengheng.system.entity.TradeRecord;
import com.shichengheng.system.enums.AccountStatus;
import com.shichengheng.system.enums.TradeStatus;
import com.shichengheng.system.enums.TradeType;
import com.shichengheng.system.exception.BusinessException;
import com.shichengheng.system.mapper.AccountMapper;
import com.shichengheng.system.mapper.TradeRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class AccountServiceImpl {

    private final AccountMapper accountMapper;
    private final TradeRecordMapper tradeRecordMapper;
    private final RedisTemplate<String, Object> redisTemplate;  // 注入 Redis

    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Void> transfer(TransferRequest request) {
        String tradeNo = request.getTradeNo();
        Long outId = request.getOutAccountId();
        Long inId = request.getInAccountId();
        BigDecimal amount = request.getAmount();

        // 1. Redis 分布式锁防重（软防）
        String lockKey = "lock:transfer:" + tradeNo;
        String lockValue = UUID.randomUUID().toString();  // 唯一值，用于释放时校验

        log.info("尝试获取 Redis 锁, tradeNo: {}, lockKey: {}", tradeNo, lockKey);

        Boolean locked = redisTemplate.opsForValue()
                .setIfAbsent(lockKey, lockValue, 30, TimeUnit.SECONDS);  // 30秒自动过期，key不存在时才能设置成功

        log.info("Redis 锁结果: {}, tradeNo: {}", locked, tradeNo);

        if (locked == null || !locked) {
            log.warn("Redis 锁拦截重复提交, tradeNo: {}", tradeNo);
            return CommonResponse.error(400, "请勿重复提交");
        }
        //注意这里同时开两个相同的post来测试，如果是send一次后，成功接收后再次send，触发的是数据库的唯一索引拦截
        try {
            Thread.sleep(5000);
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
        try{
            // 2. 插入流水（数据库唯一索引硬防）
            TradeRecord record = new TradeRecord();
            record.setTradeNo(tradeNo);
            record.setOutAccountId(outId);
            record.setInAccountId(inId);
            record.setAmount(amount);
            record.setTradeType(TradeType.TRANSFER.name());
            record.setStatus(TradeStatus.INIT.name());
            record.setCreateTime(LocalDateTime.now());

            try {
                tradeRecordMapper.insert(record);
            } catch (DuplicateKeyException e) {
                log.warn("转账重复交易被数据库拦截, tradeNo: {}", tradeNo);
                return CommonResponse.error(400, "重复交易");
            }


            // 3. 查询账户并校验
            Account outAccount = accountMapper.selectById(outId);
            Account inAccount = accountMapper.selectById(inId);
            if (outAccount == null || !AccountStatus.NORMAL.name().equals(outAccount.getStatus())) {
                throw new BusinessException("转出账户不存在或状态异常");
            }
            if (inAccount == null || !AccountStatus.NORMAL.name().equals(inAccount.getStatus())) {
                throw new BusinessException("转入账户不存在或状态异常");
            }

            // 4. 扣减转出方余额（乐观锁）
            int decreaseRows = accountMapper.decreaseBalance(outId, amount, outAccount.getVersion());
            if (decreaseRows == 0) {
                throw new BusinessException("余额不足或并发冲突，扣减失败");
            }

            // 5. 增加转入方余额
            accountMapper.increaseBalance(inId, amount);

            // 6. 更新流水状态为 SUCCESS
            record.setStatus(TradeStatus.SUCCESS.name());
            tradeRecordMapper.updateById(record);

            log.info("转账成功: tradeNo={}, out={}, in={}, amount={}", tradeNo, outId, inId, amount);
            return CommonResponse.success(null);

        } catch (Exception e) {
            log.error("转账失败, tradeNo: {}", tradeNo, e);
            throw  e;  // 触发事务回滚
        } finally {
            // 原子释放锁
            String luaScript =
                    "if redis.call('get', KEYS[1]) == ARGV[1] then " +
                            "   return redis.call('del', KEYS[1]) " +
                            "else " +
                            "   return 0 " +
                            "end";
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>();
            redisScript.setScriptText(luaScript);
            redisScript.setResultType(Long.class);
            Long result = redisTemplate.execute(redisScript, Collections.singletonList(lockKey), lockValue);
            if (result!=null && result == 1) {
                log.debug("释放 Redis 锁成功, tradeNo: {}", tradeNo);
            } else {
                log.warn("释放 Redis 锁失败，锁已不存在或值不匹配, tradeNo: {}", tradeNo);
            }
        }
    }
    /**
     * 开户
     */
    @Transactional
    public CommonResponse<Long> openAccount(OpenAccountRequest request) {
        Account account = new Account();
        account.setUserId(request.getUserId());
        account.setAccountType(request.getAccountType());
        account.setBalance(BigDecimal.ZERO);
        account.setStatus(AccountStatus.NORMAL.name());
        account.setVersion(0);
        accountMapper.insert(account);
        log.info("开户成功, accountId: {}", account.getId());
        return CommonResponse.success(account.getId());
    }
    /**
     * 充值
     */
    @Transactional(rollbackFor = Exception.class)
    public CommonResponse<Void> recharge(RechargeRequest request) {
        String tradeNo = request.getTradeNo();
        Long accountId = request.getAccountId();
        BigDecimal amount = request.getAmount();

        // Redis 锁防重
        String lockKey = "lock:recharge:" + tradeNo;
        String lockValue = UUID.randomUUID().toString();
        Boolean locked = redisTemplate.opsForValue().setIfAbsent(lockKey, lockValue, 30, TimeUnit.SECONDS);
        if (locked == null || !locked) {
            log.warn("充值重复提交被Redis拦截, tradeNo: {}", tradeNo);
            return CommonResponse.error(400, "请勿重复提交");
        }

        try {
            // 插入流水（状态 INIT）
            TradeRecord record = new TradeRecord();
            record.setTradeNo(tradeNo);
            record.setOutAccountId(0L);       // 0表示系统充值
            record.setInAccountId(accountId);
            record.setAmount(amount);
            record.setTradeType(TradeType.RECHARGE.name());
            record.setStatus(TradeStatus.INIT.name());
            record.setCreateTime(LocalDateTime.now());
            try {
                tradeRecordMapper.insert(record);
            } catch (DuplicateKeyException e) {
                log.warn("充值重复交易被数据库拦截, tradeNo: {}", tradeNo);
                return CommonResponse.error(400, "重复交易");
            }

            // 增加账户余额
            int rows = accountMapper.increaseBalance(accountId, amount);
            if (rows == 0) {
                throw new BusinessException("账户不存在或状态异常");
            }

            // 更新流水为 SUCCESS
            record.setStatus(TradeStatus.SUCCESS.name());
            tradeRecordMapper.updateById(record);

            log.info("充值成功, tradeNo: {}, accountId: {}, amount: {}", tradeNo, accountId, amount);
            return CommonResponse.success(null);
        } catch (Exception e) {
            log.error("充值失败, tradeNo: {}", tradeNo, e);
            throw e;
        } finally {
            // 原子释放锁
            String luaScript = "if redis.call('get', KEYS[1]) == ARGV[1] then return redis.call('del', KEYS[1]) else return 0 end";
            DefaultRedisScript<Long> redisScript = new DefaultRedisScript<>(luaScript, Long.class);
            Long result = redisTemplate.execute(redisScript, Collections.singletonList(lockKey), lockValue);
            if (result!=null && result == 1) {
                log.debug("释放充值锁成功, tradeNo: {}", tradeNo);
            } else {
                log.warn("释放充值锁失败, tradeNo: {}", tradeNo);
            }
        }
    }
    /**
     * 分页查询流水
     */
    public CommonResponse<Page<TradeRecord>> queryTransactions(TransactionQueryRequest request) {
        Page<TradeRecord> page = new Page<>(request.getPage(), request.getSize());
        LambdaQueryWrapper<TradeRecord> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(TradeRecord::getOutAccountId, request.getAccountId())
                .or()
                .eq(TradeRecord::getInAccountId, request.getAccountId())
                .orderByDesc(TradeRecord::getCreateTime);
        Page<TradeRecord> result = tradeRecordMapper.selectPage(page, wrapper);
        return CommonResponse.success(result);
    }

}