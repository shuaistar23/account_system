package com.shichengheng.system.service;

import com.shichengheng.system.dto.CommonResponse;
import com.shichengheng.system.dto.TransferRequest;
import com.shichengheng.system.entity.Account;
import com.shichengheng.system.entity.TradeRecord;
import com.shichengheng.system.enums.AccountStatus;
//import com.shichengheng.system.enums.TradeStatus;
import com.shichengheng.system.mapper.AccountMapper;
import com.shichengheng.system.mapper.TradeRecordMapper;
import com.shichengheng.system.service.impl.AccountServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.data.redis.core.script.DefaultRedisScript;

import java.math.BigDecimal;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AccountServiceImplTest {

    @Mock
    private AccountMapper accountMapper;

    @Mock
    private TradeRecordMapper tradeRecordMapper;

    @Mock
    private RedisTemplate<String, Object> redisTemplate;

    @Mock
    private ValueOperations<String, Object> valueOperations;  // 用于模拟 redisTemplate.opsForValue()

    @InjectMocks
    private AccountServiceImpl accountService;

    private TransferRequest validRequest;

    @BeforeEach
    void setUp() {
        validRequest = new TransferRequest();
        validRequest.setTradeNo("test-trade-001");
        validRequest.setOutAccountId(1L);
        validRequest.setInAccountId(2L);
        validRequest.setAmount(new BigDecimal("100"));
    }

    // ==================== 正常流程 ====================

    @Test
    void testTransfer_Success() {
        // 准备 Mock 数据
        Account outAccount = new Account();
        outAccount.setId(1L);
        outAccount.setBalance(new BigDecimal("1000"));
        outAccount.setVersion(0);
        outAccount.setStatus(AccountStatus.NORMAL.name());

        Account inAccount = new Account();
        inAccount.setId(2L);
        inAccount.setBalance(new BigDecimal("500"));
        inAccount.setStatus(AccountStatus.NORMAL.name());

        // Mock Redis 锁获取成功
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        // Mock 插入流水成功
        when(tradeRecordMapper.insert(any(TradeRecord.class))).thenReturn(1);

        // Mock 查询账户
        when(accountMapper.selectById(1L)).thenReturn(outAccount);
        when(accountMapper.selectById(2L)).thenReturn(inAccount);

        // Mock 扣减成功
        when(accountMapper.decreaseBalance(eq(1L), eq(new BigDecimal("100")), eq(0))).thenReturn(1);
        // Mock 增加成功
        when(accountMapper.increaseBalance(eq(2L), eq(new BigDecimal("100")))).thenReturn(1);
        // Mock 更新流水成功
        when(tradeRecordMapper.updateById(any(TradeRecord.class))).thenReturn(1);

        // 执行测试
        CommonResponse<Void> response = accountService.transfer(validRequest);

        // 验证
        assertNotNull(response);
        assertEquals(200, response.getCode());

        // 验证 insert 和 update 调用次数
        verify(tradeRecordMapper, times(1)).insert(any(TradeRecord.class));
        verify(tradeRecordMapper, times(1)).updateById(any(TradeRecord.class));
        verify(accountMapper, times(1)).decreaseBalance(eq(1L), eq(new BigDecimal("100")), eq(0));
        verify(accountMapper, times(1)).increaseBalance(eq(2L), eq(new BigDecimal("100")));

        // 验证 Redis 锁释放（在 finally 中执行，即使业务成功也会调用）
//        verify(redisTemplate, times(1)).delete(anyString());
    }

    // ==================== 异常分支 ====================

    @Test
    void testTransfer_InsufficientBalance() {
        Account outAccount = new Account();
        outAccount.setId(1L);
        outAccount.setBalance(new BigDecimal("50")); // 余额不足
        outAccount.setVersion(0);
        outAccount.setStatus(AccountStatus.NORMAL.name());

        Account inAccount = new Account();
        inAccount.setId(2L);
        inAccount.setBalance(new BigDecimal("500"));
        inAccount.setStatus(AccountStatus.NORMAL.name());

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        when(tradeRecordMapper.insert(any(TradeRecord.class))).thenReturn(1);
        when(accountMapper.selectById(1L)).thenReturn(outAccount);
        when(accountMapper.selectById(2L)).thenReturn(inAccount);

        // 模拟扣减返回 0（余额不足或版本冲突）
        when(accountMapper.decreaseBalance(eq(1L), eq(new BigDecimal("100")), eq(0))).thenReturn(0);

        // 执行测试，预期抛出 RuntimeException（事务回滚）
        assertThrows(RuntimeException.class, () -> accountService.transfer(validRequest));

        // 验证增加余额和更新流水没有被调用
        verify(accountMapper, never()).increaseBalance(anyLong(), any());
        verify(tradeRecordMapper, never()).updateById(any());
    }

    @Test
    void testTransfer_InAccountNotFound() {
        Account outAccount = new Account();
        outAccount.setId(1L);
        outAccount.setBalance(new BigDecimal("1000"));
        outAccount.setVersion(0);
        outAccount.setStatus(AccountStatus.NORMAL.name());

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        when(tradeRecordMapper.insert(any(TradeRecord.class))).thenReturn(1);
        when(accountMapper.selectById(1L)).thenReturn(outAccount);
        when(accountMapper.selectById(2L)).thenReturn(null); // 转入账户不存在

        assertThrows(RuntimeException.class, () -> accountService.transfer(validRequest));

        // 验证扣减和增加都没有执行
        verify(accountMapper, never()).decreaseBalance(anyLong(), any(), anyInt());
        verify(accountMapper, never()).increaseBalance(anyLong(), any());
    }

    @Test
    void testTransfer_RedisLockFail() {
        // Mock Redis 锁获取失败（重复提交）
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(false);

        CommonResponse<Void> response = accountService.transfer(validRequest);
        assertNotNull(response);
        assertEquals(400, response.getCode());
        assertEquals("请勿重复提交", response.getMsg());

        // 验证没有进行任何数据库操作
        verify(tradeRecordMapper, never()).insert(any());
        verify(accountMapper, never()).selectById(anyLong());
    }

    @Test
    void testTransfer_DuplicateKeyException() {
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);

        // 1. Mock insert 抛异常
        when(tradeRecordMapper.insert(any(TradeRecord.class))).thenThrow(new DuplicateKeyException("Duplicate entry"));

        // ===================== 必须加这两行 =====================
        // Mock Lua 脚本释放锁，返回 1L
        when(redisTemplate.execute(any(DefaultRedisScript.class), anyList(), anyString()))
                .thenReturn(1L);

        CommonResponse<Void> response = accountService.transfer(validRequest);
        assertEquals(400, response.getCode());
        assertEquals("重复交易", response.getMsg());

        // 验证后续操作未执行
        verify(accountMapper, never()).selectById(anyLong());
    }

    // 可选：测试转出账户状态冻结
    @Test
    void testTransfer_OutAccountFrozen() {
        Account outAccount = new Account();
        outAccount.setId(1L);
        outAccount.setBalance(new BigDecimal("1000"));
        outAccount.setVersion(0);
        outAccount.setStatus(AccountStatus.FROZEN.name()); // 冻结

        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.setIfAbsent(anyString(), anyString(), anyLong(), any(TimeUnit.class))).thenReturn(true);
        when(tradeRecordMapper.insert(any(TradeRecord.class))).thenReturn(1);
        when(accountMapper.selectById(1L)).thenReturn(outAccount);

        assertThrows(RuntimeException.class, () -> accountService.transfer(validRequest));
        verify(accountMapper, never()).decreaseBalance(anyLong(), any(), anyInt());
    }
}