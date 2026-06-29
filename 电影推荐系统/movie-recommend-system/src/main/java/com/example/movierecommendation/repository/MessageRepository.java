package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.Message;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface MessageRepository extends JpaRepository<Message, Long> {
    // 获取与某用户的对话
    @Query("SELECT m FROM Message m WHERE (m.senderId = :userId1 AND m.receiverId = :userId2) OR (m.senderId = :userId2 AND m.receiverId = :userId1) ORDER BY m.createdAt ASC")
    List<Message> findConversation(@Param("userId1") Long userId1, @Param("userId2") Long userId2);

    // 获取某用户的所有对话列表（最近消息）
    @Query(value = "SELECT m.* FROM messages m WHERE m.id IN (SELECT MAX(m2.id) FROM messages m2 WHERE m2.sender_id = :userId OR m2.receiver_id = :userId GROUP BY LEAST(m2.sender_id, m2.receiver_id), GREATEST(m2.sender_id, m2.receiver_id)) ORDER BY m.created_at DESC", nativeQuery = true)
    List<Message> findLatestConversations(@Param("userId") Long userId);

    // 未读消息数
    @Query("SELECT COUNT(m) FROM Message m WHERE m.receiverId = :userId AND m.isRead = false")
    long countUnread(@Param("userId") Long userId);

    // 标记已读
    @Modifying
    @Query("UPDATE Message m SET m.isRead = true WHERE m.receiverId = :userId AND m.senderId = :senderId AND m.isRead = false")
    void markAsRead(@Param("userId") Long userId, @Param("senderId") Long senderId);
}
