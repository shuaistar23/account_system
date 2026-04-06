package com.shichengheng.system.enums;

import lombok.Getter;

@Getter
public enum TradeStatus {
    INIT("初始化"),
    SUCCESS("成功"),
    FAIL("失败");

    private final String description;

    TradeStatus(String description) {
        this.description = description;
    }

}