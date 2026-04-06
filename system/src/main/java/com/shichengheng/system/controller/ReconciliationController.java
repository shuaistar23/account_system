package com.shichengheng.system.controller;

import com.shichengheng.system.dto.CommonResponse;
import com.shichengheng.system.dto.ReconciliationRequest;
import com.shichengheng.system.dto.ReconciliationResult;
import com.shichengheng.system.service.ReconciliationService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/reconciliation")
@RequiredArgsConstructor
public class ReconciliationController {

    private final ReconciliationService reconciliationService;

    @PostMapping("/daily")
    public CommonResponse<List<ReconciliationResult>> daily(@Valid @RequestBody(required = false) ReconciliationRequest request) {
        var date = request != null ? request.getDate() : null;
        List<ReconciliationResult> results = reconciliationService.dailyReconciliation(date);
        return CommonResponse.success(results);
    }
}