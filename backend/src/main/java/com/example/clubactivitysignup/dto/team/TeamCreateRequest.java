package com.example.clubactivitysignup.dto.team;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 发布组队招募入参（仅已报名该活动的登录用户可发布）。
 */
public record TeamCreateRequest(
        @NotNull(message = "请选择活动")
        Long activityId,

        @NotBlank(message = "请填写招募标题")
        @Size(max = 60, message = "标题不能超过 60 个字符")
        String title,

        @Size(max = 500, message = "招募说明不能超过 500 个字符")
        String description,

        @NotNull(message = "请填写需要人数")
        @Min(value = 2, message = "队伍人数至少 2 人")
        @Max(value = 50, message = "队伍人数最多 50 人")
        Integer neededCount,

        @Size(max = 100, message = "联系方式不能超过 100 个字符")
        String contact) {
}
