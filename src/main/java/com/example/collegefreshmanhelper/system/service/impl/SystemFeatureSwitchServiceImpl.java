package com.example.collegefreshmanhelper.system.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.collegefreshmanhelper.admin.service.AdminOperationLogService;
import com.example.collegefreshmanhelper.common.exception.BusinessException;
import com.example.collegefreshmanhelper.system.entity.SystemFeatureSwitch;
import com.example.collegefreshmanhelper.system.mapper.SystemFeatureSwitchMapper;
import com.example.collegefreshmanhelper.system.service.SystemFeatureSwitchService;
import com.example.collegefreshmanhelper.system.vo.SystemFeatureSwitchVO;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class SystemFeatureSwitchServiceImpl implements SystemFeatureSwitchService {

    private static final String FEATURE_FORUM = "forum";
    private static final String FEATURE_ASSISTANT = "assistant";
    private static final Set<String> SUPPORTED_FEATURES = Set.of(FEATURE_FORUM, FEATURE_ASSISTANT);

    private final SystemFeatureSwitchMapper systemFeatureSwitchMapper;
    private final AdminOperationLogService adminOperationLogService;

    @Override
    public List<SystemFeatureSwitchVO> listPublicFeatures() {
        return listAdminFeatures();
    }

    @Override
    public List<SystemFeatureSwitchVO> listAdminFeatures() {
        return systemFeatureSwitchMapper.selectList(new LambdaQueryWrapper<SystemFeatureSwitch>()
                        .in(SystemFeatureSwitch::getFeatureKey, SUPPORTED_FEATURES)
                        .orderByAsc(SystemFeatureSwitch::getFeatureKey))
                .stream()
                .map(this::toVO)
                .toList();
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SystemFeatureSwitchVO updateFeature(Long adminUserId, String featureKey, Boolean enabled, String closeMessage) {
        validateFeatureKey(featureKey);
        SystemFeatureSwitch existing = requireFeature(featureKey);
        SystemFeatureSwitch before = copy(existing);

        existing.setEnabled(Boolean.TRUE.equals(enabled) ? 1 : 0);
        existing.setCloseMessage(normalizeMessage(closeMessage, featureKey));
        existing.setUpdatedByAdminId(adminUserId);
        systemFeatureSwitchMapper.updateById(existing);

        adminOperationLogService.record(adminUserId, 7, null, "UPDATE_SYSTEM_FEATURE_SWITCH", before, existing,
                "更新系统功能开关: " + featureKey);
        return toVO(existing);
    }

    @Override
    public void assertForumEnabled() {
        assertFeatureEnabled(FEATURE_FORUM);
    }

    @Override
    public void assertAssistantEnabled() {
        assertFeatureEnabled(FEATURE_ASSISTANT);
    }

    private void assertFeatureEnabled(String featureKey) {
        SystemFeatureSwitch feature = requireFeature(featureKey);
        if (!Integer.valueOf(1).equals(feature.getEnabled())) {
            throw new BusinessException(StringUtils.hasText(feature.getCloseMessage())
                    ? feature.getCloseMessage().trim()
                    : defaultCloseMessage(featureKey));
        }
    }

    private SystemFeatureSwitch requireFeature(String featureKey) {
        validateFeatureKey(featureKey);
        SystemFeatureSwitch feature = systemFeatureSwitchMapper.selectById(featureKey);
        if (feature == null) {
            throw new BusinessException("系统功能开关不存在: " + featureKey);
        }
        return feature;
    }

    private void validateFeatureKey(String featureKey) {
        if (!SUPPORTED_FEATURES.contains(featureKey)) {
            throw new BusinessException("不支持的系统功能: " + featureKey);
        }
    }

    private String normalizeMessage(String closeMessage, String featureKey) {
        if (StringUtils.hasText(closeMessage)) {
            return closeMessage.trim();
        }
        return defaultCloseMessage(featureKey);
    }

    private String defaultCloseMessage(String featureKey) {
        return FEATURE_FORUM.equals(featureKey)
                ? "论坛交流当前已关闭，请稍后再试"
                : "智能问答当前已关闭，请稍后再试";
    }

    private SystemFeatureSwitchVO toVO(SystemFeatureSwitch feature) {
        SystemFeatureSwitchVO vo = new SystemFeatureSwitchVO();
        vo.setFeatureKey(feature.getFeatureKey());
        vo.setEnabled(Integer.valueOf(1).equals(feature.getEnabled()));
        vo.setCloseMessage(feature.getCloseMessage());
        return vo;
    }

    private SystemFeatureSwitch copy(SystemFeatureSwitch source) {
        SystemFeatureSwitch target = new SystemFeatureSwitch();
        target.setFeatureKey(source.getFeatureKey());
        target.setEnabled(source.getEnabled());
        target.setCloseMessage(source.getCloseMessage());
        target.setUpdatedByAdminId(source.getUpdatedByAdminId());
        return target;
    }
}
