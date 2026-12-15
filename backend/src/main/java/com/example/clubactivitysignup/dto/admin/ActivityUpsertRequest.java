package com.example.clubactivitysignup.dto.admin;

import com.example.clubactivitysignup.entity.ActivityCategory;
import com.example.clubactivitysignup.entity.ActivityStatus;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 管理端活动新建 / 修改统一入参（P5）。
 * <p>status 与 allowTeam 可空：修改活动时未传则沿用数据库里的原值，避免被覆盖成 null。</p>
 */
public record ActivityUpsertRequest(
        @NotBlank(message = "活动名称不能为空")
        @Size(max = 100, message = "活动名称不能超过 100 个字符")
        String title,

        @NotNull(message = "请选择活动分类")
        ActivityCategory category,

        @NotBlank(message = "请填写主办社团")
        @Size(max = 60, message = "主办方名称过长")
        String organizer,

        @NotBlank(message = "请填写活动地点")
        @Size(max = 100, message = "活动地点过长")
        String location,

        @NotNull(message = "请选择开始时间")
        LocalDateTime startTime,

        @NotNull(message = "请选择结束时间")
        LocalDateTime endTime,

        @NotNull(message = "请填写人数上限")
        @Min(value = 1, message = "人数上限至少为 1")
        Integer capacity,

        /** 可空：修改时沿用原值；新建时由 Service 固定为 NOT_STARTED。 */
        ActivityStatus status,

        @Size(max = 2000, message = "活动简介不能超过 2000 个字符")
        String description,

        @Size(max = 100, message = "主办学院名称过长")
        String college,

        @Size(max = 255, message = "活动负责人过长")
        String leaders,

        @Size(max = 255, message = "活动背景图地址过长")
        String coverUrl,

        @Size(max = 255, message = "盖章图片地址过长")
        String stampUrl,

        /** 可空：修改时沿用原值。 */
        Boolean allowTeam
) {
}
