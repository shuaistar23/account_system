package com.shichengheng.system.enums;

import lombok.Getter;

@Getter
public enum TradeType {
    TRANSFER("转账"),
    RECHARGE("充值");

    private final String description;

    TradeType(String description) {
        this.description = description;
    }

}