package com.shichengheng.system.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.shichengheng.system.dto.*;
import com.shichengheng.system.entity.TradeRecord;
import com.shichengheng.system.service.impl.AccountServiceImpl;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

@RestController                     // 标记为 REST 控制器，所有方法返回 JSON
@RequestMapping("/api/account")    // 统一前缀
@RequiredArgsConstructor          // Lombok 自动生成构造器注入
public class AccountController {

    private final AccountServiceImpl accountService;

    @PostMapping("/transfer")      // 处理 POST /api/account/transfer
    public CommonResponse<Void> transfer(@Valid @RequestBody TransferRequest request) {
        // @Valid 触发 DTO 中的校验注解
        // @RequestBody 将 JSON 自动绑定到 TransferRequest
        return accountService.transfer(request);
    }
    @PostMapping("/open")
    public CommonResponse<Long> open(@Valid @RequestBody OpenAccountRequest request) {
        return accountService.openAccount(request);
    }
    @PostMapping("/recharge")
    public CommonResponse<Void> recharge(@Valid @RequestBody RechargeRequest request) {
        return accountService.recharge(request);
    }
    @GetMapping("/transactions")
    public CommonResponse<Page<TradeRecord>> transactions(@Valid TransactionQueryRequest request) {
        return accountService.queryTransactions(request);
    }
}