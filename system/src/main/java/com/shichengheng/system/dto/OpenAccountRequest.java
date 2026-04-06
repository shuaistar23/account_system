package com.shichengheng.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class OpenAccountRequest {
    @NotNull
    private Long userId;

    private String accountType = "SAVING"; // 默认活期
}