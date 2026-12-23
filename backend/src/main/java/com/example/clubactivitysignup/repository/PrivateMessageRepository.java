package com.example.clubactivitysignup.repository;

import com.example.clubactivitysignup.entity.PrivateMessage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

/**
 * 私信数据访问层。
 */
public interface PrivateMessageRepository extends JpaRepository<PrivateMessage, Long> {

    @Query("select m from PrivateMessage m "
            + "where (m.fromUser.id = :a and m.toUser.id = :b) or (m.fromUser.id = :b and m.toUser.id = :a) "
            + "order by m.id desc")
    List<PrivateMessage> findBetween(@Param("a") Long a, @Param("b") Long b);

    @Query("select m from PrivateMessage m where m.fromUser.id = :uid or m.toUser.id = :uid order by m.createdAt desc")
    List<PrivateMessage> findAllForUser(@Param("uid") Long uid);

    long countByFromUserIdAndToUserIdAndReadFalse(Long fromId, Long toId);

    @Modifying
    @Query("update PrivateMessage m set m.read = true where m.fromUser.id = :fromId and m.toUser.id = :toId and m.read = false")
    int markRead(@Param("fromId") Long fromId, @Param("toId") Long toId);
    long countByActivityId(Long activityId);


    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Query("delete from PrivateMessage m where m.activity.id = :activityId")
    void deleteByActivityId(@Param("activityId") Long activityId);
}
