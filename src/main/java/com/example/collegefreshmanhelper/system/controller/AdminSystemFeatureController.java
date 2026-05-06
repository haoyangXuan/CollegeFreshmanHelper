package com.example.collegefreshmanhelper.system.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import com.example.collegefreshmanhelper.common.model.ApiResponse;
import com.example.collegefreshmanhelper.common.util.LoginUserContext;
import com.example.collegefreshmanhelper.system.dto.AdminFeatureSwitchUpdateRequest;
import com.example.collegefreshmanhelper.system.service.SystemFeatureSwitchService;
import com.example.collegefreshmanhelper.system.vo.SystemFeatureSwitchVO;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequiredArgsConstructor
@SaCheckRole("super-admin")
@RequestMapping("/api/admin/system/features")
public class AdminSystemFeatureController {

    private final SystemFeatureSwitchService systemFeatureSwitchService;

    @GetMapping
    public ApiResponse<List<SystemFeatureSwitchVO>> listAdminFeatures() {
        return ApiResponse.success(systemFeatureSwitchService.listAdminFeatures());
    }

    @PutMapping("/{featureKey}")
    public ApiResponse<SystemFeatureSwitchVO> updateFeature(
            @PathVariable String featureKey,
            @Valid @RequestBody AdminFeatureSwitchUpdateRequest request) {
        return ApiResponse.success(systemFeatureSwitchService.updateFeature(
                LoginUserContext.getCurrentUserId(),
                featureKey,
                request.getEnabled(),
                request.getCloseMessage()
        ));
    }
}
