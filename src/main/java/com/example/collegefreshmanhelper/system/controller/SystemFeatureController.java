package com.example.collegefreshmanhelper.system.controller;

import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.system.service.SystemFeatureSwitchService;
import com.example.collegefreshmanhelper.system.vo.SystemFeatureSwitchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@RequestMapping("/api/system/features")
public class SystemFeatureController {

    private final SystemFeatureSwitchService systemFeatureSwitchService;

    @GetMapping
    public ApiResponse<List<SystemFeatureSwitchVO>> listPublicFeatures() {
        return ApiResponse.success(systemFeatureSwitchService.listPublicFeatures());
    }
}
