package com.shichengheng.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class TransferRequest {
    @NotNull  // 校验：该字段不能为空
    private String tradeNo;

    @NotNull
    private Long outAccountId;

    @NotNull
    private Long inAccountId;

    @NotNull
    private BigDecimal amount;
}