package com.example.clubactivitysignup.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDateTime;

/**
 * 平台用户（学生 / 管理员）。
 */
@Entity
@Table(name = "sys_user")
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "登录账号不能为空")
    @Size(min = 3, max = 20, message = "账号长度需在 3-20 个字符之间")
    @Column(nullable = false, unique = true, length = 50)
    private String username;

    /**
     * BCrypt 密文（60 字符）。明文长度与格式校验放在 RegisterRequest / 页面表单层，
     * 实体层不能再限制 6-30，否则密文会被判为超长。
     */
    @Column(nullable = false, length = 100)
    private String password;

    @NotBlank(message = "请填写真实姓名")
    @Size(max = 50, message = "姓名过长")
    @Column(name = "real_name", nullable = false, length = 50)
    private String realName;

    @Size(max = 30, message = "学号过长")
    @Column(name = "student_no", unique = true, length = 30)
    private String studentNo;

    @Size(max = 20, message = "联系电话过长")
    @Column(length = 20)
    private String phone;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private UserRole role = UserRole.STUDENT;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public User() {
    }

    public User(String username, String password, String realName, String studentNo, String phone, UserRole role) {
        this.username = username;
        this.password = password;
        this.realName = realName;
        this.studentNo = studentNo;
        this.phone = phone;
        this.role = role;
        this.createdAt = LocalDateTime.now();
    }

    public boolean isAdmin() {
        return this.role == UserRole.ADMIN;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRealName() {
        return realName;
    }

    public void setRealName(String realName) {
        this.realName = realName;
    }

    public String getStudentNo() {
        return studentNo;
    }

    public void setStudentNo(String studentNo) {
        this.studentNo = studentNo;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public UserRole getRole() {
        return role;
    }

    public void setRole(UserRole role) {
        this.role = role;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
