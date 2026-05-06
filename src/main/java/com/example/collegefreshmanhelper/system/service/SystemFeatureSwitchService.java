package com.example.collegefreshmanhelper.system.service;

import com.example.collegefreshmanhelper.system.vo.SystemFeatureSwitchVO;

import java.util.List;

public interface SystemFeatureSwitchService {

    List<SystemFeatureSwitchVO> listPublicFeatures();

    List<SystemFeatureSwitchVO> listAdminFeatures();

    SystemFeatureSwitchVO updateFeature(Long adminUserId, String featureKey, Boolean enabled, String closeMessage);

    void assertForumEnabled();

    void assertAssistantEnabled();
}
