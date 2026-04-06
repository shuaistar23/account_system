package com.shichengheng.system.dto;

import lombok.Data;
import java.math.BigDecimal;

@Data
public class ReconciliationResult {
    private Long accountId;
    private BigDecimal totalIn;   // 当日总入账
    private BigDecimal totalOut;  // 当日总出账
    private BigDecimal currentBalance; // 当前余额
    private BigDecimal expectedBalance; // 理论余额（如果有历史快照）
    private BigDecimal difference; // 差异 = currentBalance - expectedBalance
}