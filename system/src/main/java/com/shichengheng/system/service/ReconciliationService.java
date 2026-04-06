package com.shichengheng.system.service;

import com.shichengheng.system.dto.ReconciliationResult;
import com.shichengheng.system.entity.Account;
import com.shichengheng.system.mapper.AccountMapper;
import com.shichengheng.system.mapper.TradeRecordMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
//import java.util.stream.Collectors;

@Slf4j
@Service
@RequiredArgsConstructor
public class ReconciliationService {

    private final TradeRecordMapper tradeRecordMapper;
    private final AccountMapper accountMapper;

    public List<ReconciliationResult> dailyReconciliation(LocalDate date) {
        if (date == null) {
            date = LocalDate.now().minusDays(1); // 默认昨天
        }
        log.info("开始执行每日对账，日期：{}", date);

        // 1. 查询入账统计
        List<Map<String, Object>> inList = tradeRecordMapper.sumInByDate(date);
        Map<Long, BigDecimal> inMap = new HashMap<>();
        for (Map<String, Object> map : inList) {
            Long accountId = ((Number) map.get("accountId")).longValue();
            BigDecimal totalIn = (BigDecimal) map.get("totalIn");
            inMap.put(accountId, totalIn);
        }

        // 2. 查询出账统计
        List<Map<String, Object>> outList = tradeRecordMapper.sumOutByDate(date);
        Map<Long, BigDecimal> outMap = new HashMap<>();
        for (Map<String, Object> map : outList) {
            Long accountId = ((Number) map.get("accountId")).longValue();
            BigDecimal totalOut = (BigDecimal) map.get("totalOut");
            outMap.put(accountId, totalOut);
        }

        // 3. 获取所有账户（涉及到的账户）
        Set<Long> allAccountIds = new HashSet<>();
        allAccountIds.addAll(inMap.keySet());
        allAccountIds.addAll(outMap.keySet());

        List<ReconciliationResult> results = new ArrayList<>();

        for (Long accountId : allAccountIds) {
            BigDecimal totalIn = inMap.getOrDefault(accountId, BigDecimal.ZERO);
            BigDecimal totalOut = outMap.getOrDefault(accountId, BigDecimal.ZERO);
//            BigDecimal netChange = totalIn.subtract(totalOut);

            // 获取当前余额
            Account account = accountMapper.selectById(accountId);
            BigDecimal currentBalance = account != null ? account.getBalance() : BigDecimal.ZERO;

            // 简化：理论期末余额 = 期初余额 + 净变动。由于没有期初快照，我们只计算净变动，不对比理论余额
            // 这里我们只输出统计，不进行严格核对。可以增加一个字段：expectedBalance 需要历史快照
            // 为了演示，我们只输出入账、出账和当前余额，让用户自行判断

            ReconciliationResult result = new ReconciliationResult();
            result.setAccountId(accountId);
            result.setTotalIn(totalIn);
            result.setTotalOut(totalOut);
            result.setCurrentBalance(currentBalance);
            // 理论余额暂不计算，留作扩展
            result.setExpectedBalance(null);
            result.setDifference(null);
            results.add(result);
        }

        // 按账户ID排序
        results.sort(Comparator.comparing(ReconciliationResult::getAccountId));
        return results;
    }
}