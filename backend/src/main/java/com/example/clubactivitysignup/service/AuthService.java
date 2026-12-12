package com.example.clubactivitysignup.service;

import com.example.clubactivitysignup.common.BizException;
import com.example.clubactivitysignup.dto.auth.AuthResponse;
import com.example.clubactivitysignup.dto.auth.LoginRequest;
import com.example.clubactivitysignup.dto.auth.RegisterRequest;
import com.example.clubactivitysignup.dto.auth.UserInfo;
import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import com.example.clubactivitysignup.repository.UserRepository;
import com.example.clubactivitysignup.security.JwtService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;

/**
 * REST 认证业务：注册、登录、当前用户。
 * <p>密码统一 BCrypt 存储；登录失败统一返回 401，避免暴露账号是否存在。</p>
 */
@Service
@Transactional(readOnly = true)
public class AuthService {

    private static final Logger log = LoggerFactory.getLogger(AuthService.class);

    private final UserRepository userRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final LoginAttemptService loginAttemptService;

    public AuthService(UserRepository userRepository, PasswordEncoder passwordEncoder, JwtService jwtService,
                       LoginAttemptService loginAttemptService) {
        this.userRepository = userRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.loginAttemptService = loginAttemptService;
    }

    @Transactional
    public AuthResponse register(RegisterRequest request) {
        String username = request.username().trim();
        if (userRepository.existsByUsername(username)) {
            throw new BizException(409, "账号 " + username + " 已被注册，请换一个");
        }
        String studentNo = StringUtils.hasText(request.studentNo()) ? request.studentNo().trim() : null;
        if (studentNo != null && userRepository.existsByStudentNo(studentNo)) {
            throw new BizException(409, "学号 " + studentNo + " 已注册，请直接登录");
        }

        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(request.password()));
        user.setRealName(request.realName().trim());
        user.setStudentNo(studentNo);
        user.setPhone(StringUtils.hasText(request.phone()) ? request.phone().trim() : null);
        user.setRole(UserRole.STUDENT);
        user.setCreatedAt(LocalDateTime.now());
        User saved = userRepository.save(user);
        return AuthResponse.of(jwtService.generate(saved), jwtService.getExpireSeconds(), UserInfo.from(saved));
    }

    public AuthResponse login(LoginRequest request) {
        String username = request.username().trim();
        if (loginAttemptService.isLocked(username)) {
            long minutes = Math.max(1, (loginAttemptService.remainingSeconds(username) + 59) / 60);
            log.warn("登录被拒绝：账号锁定中 username={} 剩余约 {} 分钟", username, minutes);
            throw new BizException(429, "登录失败次数过多，账号已临时锁定，请 " + minutes + " 分钟后再试");
        }
        User user = userRepository.findByUsername(username).orElse(null);
        if (user == null || !passwordEncoder.matches(request.password(), user.getPassword())) {
            loginAttemptService.recordFailure(username);
            log.warn("登录失败 username={}", username);
            throw new BizException(401, "账号或密码错误");
        }
        loginAttemptService.clearFailures(username);
        log.info("登录成功 username={} userId={} role={}", username, user.getId(), user.getRole());
        return AuthResponse.of(jwtService.generate(user), jwtService.getExpireSeconds(), UserInfo.from(user));
    }

    public UserInfo currentUser(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new BizException(401, "用户不存在或已被删除"));
        return UserInfo.from(user);
    }
}
