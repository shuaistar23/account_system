package com.shichengheng.system.enums;

import lombok.Getter;
import lombok.NonNull;

@Getter
public enum AccountStatus {
    NORMAL("正常"),
    FROZEN("冻结");

    private final String description;

    AccountStatus(String description) {
        this.description = description;
    }

    public static @NonNull AccountStatus fromCode(String code) {
        for (AccountStatus status : values()) {
            if (status.name().equals(code)) {
                return status;
            }
        }
        throw new IllegalArgumentException("未知账户状态: " + code);
    }
}