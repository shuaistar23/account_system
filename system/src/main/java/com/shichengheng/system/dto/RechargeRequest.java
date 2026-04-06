package com.shichengheng.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class RechargeRequest {
    @NotNull
    private String tradeNo;
    @NotNull
    private Long accountId;
    @NotNull
    private BigDecimal amount;
}