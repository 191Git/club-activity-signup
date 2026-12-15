package com.example.clubactivitysignup.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import org.springframework.format.annotation.DateTimeFormat;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 活动实体，平台的核心业务数据。
 */
@Entity
@Table(name = "activity")
public class Activity {

    private static final DateTimeFormatter SHORT_TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");
    private static final DateTimeFormatter FULL_TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "活动名称不能为空")
    @Size(max = 100, message = "活动名称不能超过 100 个字符")
    @Column(nullable = false, length = 100)
    private String title;

    @NotNull(message = "请选择活动分类")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ActivityCategory category;

    @NotBlank(message = "请填写主办社团")
    @Size(max = 60, message = "主办方名称过长")
    @Column(nullable = false, length = 60)
    private String organizer;

    /** 主办学院，选填。 */
    @Size(max = 100, message = "主办学院名称过长")
    @Column(length = 100)
    private String college;

    /** 活动负责人，多人用英文逗号分隔。 */
    @Size(max = 255, message = "活动负责人过长")
    @Column(length = 255)
    private String leaders;

    @Size(max = 255, message = "活动背景图地址过长")
    @Column(name = "cover_url", length = 255)
    private String coverUrl;

    @Size(max = 255, message = "盖章图片地址过长")
    @Column(name = "stamp_url", length = 255)
    private String stampUrl;

    @NotBlank(message = "请填写活动地点")
    @Size(max = 100, message = "活动地点过长")
    @Column(nullable = false, length = 100)
    private String location;

    @NotNull(message = "请选择开始时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @Column(name = "start_time", nullable = false)
    private LocalDateTime startTime;

    @NotNull(message = "请选择结束时间")
    @DateTimeFormat(pattern = "yyyy-MM-dd'T'HH:mm")
    @Column(name = "end_time", nullable = false)
    private LocalDateTime endTime;

    @NotNull(message = "请填写人数上限")
    @Min(value = 1, message = "人数上限至少为 1")
    @Column(nullable = false)
    private Integer capacity;

    @NotNull(message = "请选择活动状态")
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private ActivityStatus status = ActivityStatus.NOT_STARTED;

    /** 活动简介，纯文本，选填。 */
    @Size(max = 2000, message = "活动简介不能超过 2000 个字符")
    @Column(columnDefinition = "TEXT")
    private String description;

    /** 审批 / 发布状态。 */
    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "approval_status", nullable = false, length = 20)
    private ApprovalStatus approvalStatus = ApprovalStatus.DRAFT;

    /** 学校审批意见（驳回原因）。 */
    @Size(max = 255, message = "审批意见不能超过 255 个字符")
    @Column(name = "approval_remark", length = 255)
    private String approvalRemark;

    @Column(name = "submitted_at")
    private LocalDateTime submittedAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "published_at")
    private LocalDateTime publishedAt;

    /** 提交人（社团管理员）。 */
    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "applicant_id")
    private User applicant;

    /** 是否开放组队招募：多人活动开启后，学生可在详情页发布招人消息。 */
    @Column(name = "allow_team", nullable = false)
    private boolean allowTeam = true;

    /** 浏览次数：进入详情页停留超过 5 秒计一次。 */
    @Column(name = "view_count", nullable = false)
    private int viewCount = 0;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    /** 已报名人数，由 Service 层填充，不参与持久化。 */
    @Transient
    private int registeredCount;

    /** 期待人数，由 Service 层填充。 */
    @Transient
    private int wishCount;

    public Activity() {
    }

    // ---------------- 展示与业务辅助方法 ----------------

    /** 剩余名额。 */
    public int getRemainingSeats() {
        int left = (capacity == null ? 0 : capacity) - registeredCount;
        return Math.max(left, 0);
    }

    public boolean isFull() {
        return getRemainingSeats() <= 0;
    }

    public int getOccupancyPercent() {
        if (capacity == null || capacity <= 0) {
            return 0;
        }
        int percent = (int) Math.round(registeredCount * 100.0 / capacity);
        return Math.min(percent, 100);
    }

    /** 是否已发布（对学生可见）。 */
    public boolean isPublished() {
        return approvalStatus != null && approvalStatus.isPubliclyVisible();
    }

    /** 是否可以报名：已发布 + 运行状态允许 + 未满。 */
    public boolean isSignupAvailable() {
        return isPublished() && status != null && status.isSignupOpen() && !isFull();
    }

    /** 活动简介纯文本（换行由页面样式保留）。 */
    public String getDescriptionText() {
        return description == null ? "" : description.trim();
    }

    /** 纯文本摘要，用于卡片与分享描述。 */
    public String getDescriptionExcerpt() {
        String plain = getDescriptionText().replaceAll("\\s+", " ");
        return plain.length() <= 88 ? plain : plain.substring(0, 88) + "…";
    }

    /** 分享用的描述（最长 120 字）。 */
    public String getShareText() {
        String plain = getDescriptionText().replaceAll("\\s+", " ");
        return plain.length() <= 120 ? plain : plain.substring(0, 120) + "…";
    }

    public String getStartTimeText() {
        return startTime == null ? "" : startTime.format(FULL_TIME);
    }

    public String getEndTimeText() {
        return endTime == null ? "" : endTime.format(FULL_TIME);
    }

    public String getShortStartTime() {
        return startTime == null ? "" : startTime.format(SHORT_TIME);
    }

    public Integer getMonthDay() {
        return startTime == null ? null : startTime.getDayOfMonth();
    }

    public String getMonthText() {
        return startTime == null ? "" : startTime.getMonthValue() + "月";
    }

    /** 活动时长文案，例如“2 小时 30 分钟”。 */
    public String getDurationText() {
        if (startTime == null || endTime == null) {
            return "";
        }
        Duration duration = Duration.between(startTime, endTime);
        long hours = duration.toHours();
        long minutes = duration.toMinutesPart();
        StringBuilder sb = new StringBuilder();
        if (hours > 0) {
            sb.append(hours).append(" 小时");
        }
        if (minutes > 0) {
            if (sb.length() > 0) {
                sb.append(' ');
            }
            sb.append(minutes).append(" 分钟");
        }
        return sb.length() == 0 ? "不足 1 分钟" : sb.toString();
    }

    /** 提交人展示名。 */
    public String getApplicantName() {
        return applicant == null ? "系统导入" : applicant.getRealName();
    }

    // ---------------- getter / setter ----------------

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public ActivityCategory getCategory() {
        return category;
    }

    public void setCategory(ActivityCategory category) {
        this.category = category;
    }

    public String getOrganizer() {
        return organizer;
    }

    public void setOrganizer(String organizer) {
        this.organizer = organizer;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public void setStartTime(LocalDateTime startTime) {
        this.startTime = startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }

    public void setEndTime(LocalDateTime endTime) {
        this.endTime = endTime;
    }

    public Integer getCapacity() {
        return capacity;
    }

    public void setCapacity(Integer capacity) {
        this.capacity = capacity;
    }

    public ActivityStatus getStatus() {
        return status;
    }

    public void setStatus(ActivityStatus status) {
        this.status = status;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isAllowTeam() {
        return allowTeam;
    }

    public void setAllowTeam(boolean allowTeam) {
        this.allowTeam = allowTeam;
    }

    public int getViewCount() {
        return viewCount;
    }

    public void setViewCount(int viewCount) {
        this.viewCount = viewCount;
    }

    public int getWishCount() {
        return wishCount;
    }

    public void setWishCount(int wishCount) {
        this.wishCount = wishCount;
    }

    /** 热度分值 = 报名 ×3 + 期待 ×2 + 浏览 ÷5。 */
    public int getHeatScore() {
        return registeredCount * 3 + wishCount * 2 + viewCount / 5;
    }

    /** 热度等级：hot 最火（亮红）/ warm 较火（橙红）/ cool 一般（淡红）。 */
    public String getHeatLevel() {
        int score = getHeatScore();
        if (score >= 25) {
            return "hot";
        }
        if (score >= 10) {
            return "warm";
        }
        return "cool";
    }

    /** 热度文案，作为火花图标提示。 */
    public String getHeatLabel() {
        return switch (getHeatLevel()) {
            case "hot" -> "人气爆棚";
            case "warm" -> "热度上升";
            default -> "刚刚起步";
        };
    }

    public ApprovalStatus getApprovalStatus() {
        return approvalStatus;
    }

    public void setApprovalStatus(ApprovalStatus approvalStatus) {
        this.approvalStatus = approvalStatus;
    }

    public String getApprovalRemark() {
        return approvalRemark;
    }

    public void setApprovalRemark(String approvalRemark) {
        this.approvalRemark = approvalRemark;
    }

    public LocalDateTime getSubmittedAt() {
        return submittedAt;
    }

    public void setSubmittedAt(LocalDateTime submittedAt) {
        this.submittedAt = submittedAt;
    }

    public LocalDateTime getApprovedAt() {
        return approvedAt;
    }

    public void setApprovedAt(LocalDateTime approvedAt) {
        this.approvedAt = approvedAt;
    }

    public LocalDateTime getPublishedAt() {
        return publishedAt;
    }

    public void setPublishedAt(LocalDateTime publishedAt) {
        this.publishedAt = publishedAt;
    }

    public User getApplicant() {
        return applicant;
    }

    public void setApplicant(User applicant) {
        this.applicant = applicant;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }

    public String getCollege() {
        return college;
    }

    public void setCollege(String college) {
        this.college = college;
    }

    public String getLeaders() {
        return leaders;
    }

    public void setLeaders(String leaders) {
        this.leaders = leaders;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public void setCoverUrl(String coverUrl) {
        this.coverUrl = coverUrl;
    }

    public String getStampUrl() {
        return stampUrl;
    }

    public void setStampUrl(String stampUrl) {
        this.stampUrl = stampUrl;
    }

    public int getRegisteredCount() {
        return registeredCount;
    }

    public void setRegisteredCount(int registeredCount) {
        this.registeredCount = registeredCount;
    }
}
