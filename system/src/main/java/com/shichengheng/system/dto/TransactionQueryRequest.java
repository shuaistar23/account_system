package com.shichengheng.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class TransactionQueryRequest {
    @NotNull
    private Long accountId;
    private Integer page = 1;
    private Integer size = 10;
}