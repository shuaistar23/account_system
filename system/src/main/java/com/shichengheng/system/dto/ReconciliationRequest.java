package com.shichengheng.system.dto;

import lombok.Data;
import java.time.LocalDate;

@Data
public class ReconciliationRequest {
    private LocalDate date; // 对账日期，不传则默认昨天
}