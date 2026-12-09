package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.User;
import com.example.clubactivitysignup.entity.UserRole;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

/**
 * 用户数据访问层。
 */
public interface UserRepository extends JpaRepository<User, Long> {

    Optional<User> findByUsername(String username);

    boolean existsByUsername(String username);

    boolean existsByStudentNo(String studentNo);

    long countByRole(UserRole role);
}
