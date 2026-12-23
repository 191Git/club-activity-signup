package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.TeamMember;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 队伍成员数据访问层。
 */
public interface TeamMemberRepository extends JpaRepository<TeamMember, Long> {

    List<TeamMember> findByRecruitIdOrderByJoinedAtAsc(Long recruitId);

    boolean existsByRecruitIdAndUserId(Long recruitId, Long userId);

    Optional<TeamMember> findByRecruitIdAndUserId(Long recruitId, Long userId);

    long countByRecruitId(Long recruitId);

    long countByRecruitIdAndUserId(Long recruitId, Long userId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TeamMember m where m.recruit.id = :recruitId")
    void deleteByRecruitId(@Param("recruitId") Long recruitId);
}
