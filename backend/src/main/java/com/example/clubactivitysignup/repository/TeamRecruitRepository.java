package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.TeamRecruit;
import com.example.clubactivitysignup.entity.TeamStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 组队招募数据访问层。
 */
public interface TeamRecruitRepository extends JpaRepository<TeamRecruit, Long> {

    Page<TeamRecruit> findAllByOrderByCreatedAtDesc(Pageable pageable);

    List<TeamRecruit> findByActivityIdOrderByCreatedAtDesc(Long activityId);

    List<TeamRecruit> findByCaptainIdOrderByCreatedAtDesc(Long captainId);

    long countByStatus(TeamStatus status);

    long countByActivityId(Long activityId);

    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from TeamRecruit t where t.activity.id = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}
