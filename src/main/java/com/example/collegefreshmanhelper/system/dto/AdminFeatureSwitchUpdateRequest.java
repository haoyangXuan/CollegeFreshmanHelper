package com.example.collegefreshmanhelper.system.dto;

import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AdminFeatureSwitchUpdateRequest {

    @NotNull(message = "不能为空")
    private Boolean enabled;

    private String closeMessage;
}
