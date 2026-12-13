package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.UserBlock;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * 拉黑关系数据访问层。
 */
public interface UserBlockRepository extends JpaRepository<UserBlock, Long> {

    boolean existsByBlockerIdAndBlockedId(Long blockerId, Long blockedId);

    List<UserBlock> findByBlockerIdOrderByCreatedAtDesc(Long blockerId);

    void deleteByBlockerIdAndBlockedId(Long blockerId, Long blockedId);
}
