package com.example.collegefreshmanhelper.system.vo;

import lombok.Data;

@Data
public class SystemFeatureSwitchVO {

    private String featureKey;

    private boolean enabled;

    private String closeMessage;
}
