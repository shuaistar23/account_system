package com.shichengheng.system.dto;

import lombok.Data;

@Data
public class CommonResponse<T> {
    private int code;
    private String msg;
    private T data;

    // 成功时的静态工厂方法
    public static <T> CommonResponse<T> success(T data) {
        CommonResponse<T> resp = new CommonResponse<>();
        resp.setCode(200);
        resp.setMsg("success");
        resp.setData(data);
        return resp;
    }

    // 失败时的静态工厂方法
    public static <T> CommonResponse<T> error(int code, String msg) {
        CommonResponse<T> resp = new CommonResponse<>();
        resp.setCode(code);
        resp.setMsg(msg);
        return resp;
    }
}