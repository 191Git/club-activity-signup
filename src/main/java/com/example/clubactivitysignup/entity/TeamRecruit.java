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
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 组队招募消息：针对某个活动，由发起人（队长）发布，招满为止。
 */
@Entity
@Table(name = "team_recruit")
public class TeamRecruit {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @NotNull
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "captain_id", nullable = false)
    private User captain;

    @NotBlank(message = "请填写招募标题")
    @Size(max = 60, message = "标题不能超过 60 个字符")
    @Column(nullable = false, length = 60)
    private String title;

    @Size(max = 2000, message = "招募说明不能超过 2000 个字符")
    @Column(columnDefinition = "TEXT")
    private String description;

    /** 队伍总人数（含队长）。 */
    @NotNull(message = "请填写队伍人数")
    @Min(value = 2, message = "队伍人数至少 2 人")
    @Max(value = 50, message = "队伍人数最多 50 人")
    @Column(name = "needed_count", nullable = false)
    private Integer neededCount;

    @Size(max = 100, message = "联系方式不能超过 100 个字符")
    @Column(length = 100)
    private String contact;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TeamStatus status = TeamStatus.OPEN;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    /** 已加入人数，由 Service 填充。 */
    @Transient
    private int memberCount;

    public TeamRecruit() {
    }

    public int getRemaining() {
        int left = (neededCount == null ? 0 : neededCount) - memberCount;
        return Math.max(left, 0);
    }

    public boolean isFull() {
        return getRemaining() <= 0;
    }

    /** 招募卡片上的一句话说明。 */
    public String getSummary() {
        if (description == null || description.isBlank()) {
            return "队长暂未填写招募说明。";
        }
        String plain = description.replaceAll("\\s+", " ").trim();
        return plain.length() <= 70 ? plain : plain.substring(0, 70) + "…";
    }

    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(TIME_FORMAT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Activity getActivity() {
        return activity;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    public User getCaptain() {
        return captain;
    }

    public void setCaptain(User captain) {
        this.captain = captain;
    }

    public String getTitle() {
        return title;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public Integer getNeededCount() {
        return neededCount;
    }

    public void setNeededCount(Integer neededCount) {
        this.neededCount = neededCount;
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) {
        this.contact = contact;
    }

    public TeamStatus getStatus() {
        return status;
    }

    public void setStatus(TeamStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public int getMemberCount() {
        return memberCount;
    }

    public void setMemberCount(int memberCount) {
        this.memberCount = memberCount;
    }
}
