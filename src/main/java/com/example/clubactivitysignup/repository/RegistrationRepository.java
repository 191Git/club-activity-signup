package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.ApprovalStatus;
import com.example.clubactivitysignup.entity.Registration;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

/**
 * 报名记录数据访问层。
 */
public interface RegistrationRepository extends JpaRepository<Registration, Long> {

    List<Registration> findByUserIdOrderByCreatedAtDesc(Long userId);

    List<Registration> findByActivityIdOrderByCreatedAtAsc(Long activityId);

    Optional<Registration> findByActivityIdAndUserId(Long activityId, Long userId);

    boolean existsByActivityIdAndUserId(Long activityId, Long userId);

    long countByActivityId(Long activityId);

    long countByUserId(Long userId);

    void deleteByActivityId(Long activityId);

    /** 已发布活动里报名人数最多的活动：[活动, 报名数]。 */
    @Query("select r.activity, count(r) from Registration r "
            + "where r.activity.approvalStatus = :approval group by r.activity order by count(r) desc")
    List<Object[]> findTopActivitiesByRegistrations(@Param("approval") ApprovalStatus approval, Pageable pageable);

    /** 已发布活动的报名分类分布：[分类, 报名数]。 */
    @Query("select r.activity.category, count(r) from Registration r "
            + "where r.activity.approvalStatus = :approval group by r.activity.category")
    List<Object[]> countGroupByCategory(@Param("approval") ApprovalStatus approval);

    /** 最近报名记录（仅已发布活动）。 */
    @Query("select r from Registration r where r.activity.approvalStatus = :approval order by r.createdAt desc")
    List<Registration> findRecent(@Param("approval") ApprovalStatus approval, Pageable pageable);

    /** 已发布活动的报名总人次。 */
    long countByActivity_ApprovalStatus(ApprovalStatus approvalStatus);
}
