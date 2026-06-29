package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.FriendRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;
import java.util.Optional;

public interface FriendRequestRepository extends JpaRepository<FriendRequest, Long> {
    // 发出的请求
    List<FriendRequest> findBySenderIdOrderByCreatedAtDesc(Long senderId);
    // 收到的请求
    List<FriendRequest> findByReceiverIdOrderByCreatedAtDesc(Long receiverId);
    // 特定请求
    Optional<FriendRequest> findBySenderIdAndReceiverId(Long senderId, Long receiverId);
    // 已接受的好友（双向）
    @Query("SELECT f FROM FriendRequest f WHERE (f.senderId = :userId OR f.receiverId = :userId) AND f.status = 'accepted'")
    List<FriendRequest> findAcceptedFriends(@Param("userId") Long userId);
    // 待处理请求计数
    long countByReceiverIdAndStatus(Long receiverId, String status);
}
