package com.example.clubactivitysignup.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 活动讨论区留言：学生可向平台管理员 / 活动负责人咨询。
 * <p>staff=true 表示官方（管理员、学校审批员）或活动负责人回复，页面用不同样式的消息框区分。</p>
 */
@Entity
@Table(name = "activity_comment")
public class ActivityComment {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "activity_id", nullable = false)
    private Activity activity;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(nullable = false, length = 500)
    private String content;

    /** 是否官方 / 负责人回复。 */
    @Column(nullable = false)
    private boolean staff;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public ActivityComment() {
    }

    public ActivityComment(Activity activity, User user, String content, boolean staff) {
        this.activity = activity;
        this.user = user;
        this.content = content;
        this.staff = staff;
        this.createdAt = LocalDateTime.now();
    }

    public String getCreatedAtText() {
        return createdAt == null ? "" : createdAt.format(TIME);
    }

    /** 官方身份标签，非官方返回空串。 */
    public String getStaffLabel() {
        if (!staff) {
            return "";
        }
        return user != null && user.getRole() != null && user.getRole().canApproveActivity()
                ? "学校审批员" : "平台/负责人";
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

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public String getContent() {
        return content;
    }

    public void setContent(String content) {
        this.content = content;
    }

    public boolean isStaff() {
        return staff;
    }

    public void setStaff(boolean staff) {
        this.staff = staff;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
