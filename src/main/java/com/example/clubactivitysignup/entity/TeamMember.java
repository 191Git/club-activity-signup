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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 队伍成员：某用户加入某个组队招募。
 */
@Entity
@Table(name = "team_member",
        uniqueConstraints = @UniqueConstraint(name = "uk_team_member",
                columnNames = {"recruit_id", "user_id"}))
public class TeamMember {

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "recruit_id", nullable = false)
    private TeamRecruit recruit;

    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "joined_at", nullable = false)
    private LocalDateTime joinedAt = LocalDateTime.now();

    public TeamMember() {
    }

    public TeamMember(TeamRecruit recruit, User user) {
        this.recruit = recruit;
        this.user = user;
        this.joinedAt = LocalDateTime.now();
    }

    public String getJoinedAtText() {
        return joinedAt == null ? "" : joinedAt.format(TIME_FORMAT);
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public TeamRecruit getRecruit() {
        return recruit;
    }

    public void setRecruit(TeamRecruit recruit) {
        this.recruit = recruit;
    }

    public User getUser() {
        return user;
    }

    public void setUser(User user) {
        this.user = user;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
