package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

/**
 * 用户业务层：注册、登录校验。
 */
@Service
@Transactional(readOnly = true)
public class UserService {

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(UserRepository userRepository, PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /** 注册：账号、学号不允许重复；密码统一 BCrypt 存储。 */
    @Transactional
    public User register(User form) {
        if (userRepository.existsByUsername(form.getUsername().trim())) {
            throw new BusinessException("账号 " + form.getUsername() + " 已被注册，请换一个");
        }
        if (StringUtils.hasText(form.getStudentNo())
                && userRepository.existsByStudentNo(form.getStudentNo().trim())) {
            throw new BusinessException("学号 " + form.getStudentNo() + " 已注册，请直接登录");
        }

        User user = new User();
        user.setUsername(form.getUsername().trim());
        user.setPassword(passwordEncoder.encode(form.getPassword()));
        user.setRealName(form.getRealName());
        user.setStudentNo(StringUtils.hasText(form.getStudentNo()) ? form.getStudentNo().trim() : null);
        user.setPhone(form.getPhone());
        user.setRole(UserRole.STUDENT);
        user.setCreatedAt(LocalDateTime.now());
        return userRepository.save(user);
    }

    /** 登录校验：BCrypt 比对，返回用户表示成功。 */
    public Optional<User> login(String username, String password) {
        if (!StringUtils.hasText(username) || !StringUtils.hasText(password)) {
            return Optional.empty();
        }
        return userRepository.findByUsername(username.trim())
                .filter(user -> passwordEncoder.matches(password, user.getPassword()));
    }

    public Optional<User> findById(Long id) {
        return id == null ? Optional.empty() : userRepository.findById(id);
    }

    public Optional<User> findByUsername(String username) {
        return userRepository.findByUsername(username);
    }

    public long countAll() {
        return userRepository.count();
    }

    public List<User> findAll() {
        return userRepository.findAll();
    }
}
