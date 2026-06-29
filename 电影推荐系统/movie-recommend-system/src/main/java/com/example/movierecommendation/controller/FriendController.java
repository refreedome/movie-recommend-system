package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.service.NotificationService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/friends")
public class FriendController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private FriendRequestRepository friendRequestRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private NotificationService notificationService;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    // 发送好友申请
    @PostMapping("/request/{userId}")
    public ApiResponse<?> sendRequest(@RequestHeader("Authorization") String token,
                                      @PathVariable Long userId) {
        Long senderId = uid(token);
        if (senderId.equals(userId)) return ApiResponse.fail(400, "不能添加自己为好友");
        if (friendRequestRepository.findBySenderIdAndReceiverId(senderId, userId).isPresent())
            return ApiResponse.fail(400, "已发送过申请");
        FriendRequest req = new FriendRequest();
        req.setSenderId(senderId);
        req.setReceiverId(userId);
        req.setStatus("pending");
        friendRequestRepository.save(req);
        User sender = userRepository.findById(senderId).orElse(null);
        notificationService.createNotification(userId, "friend_request",
                (sender != null ? sender.getUsername() : "用户") + " 请求添加你为好友", null);
        return ApiResponse.success("申请已发送");
    }

    // 接受好友申请
    @PutMapping("/request/{requestId}/accept")
    public ApiResponse<?> accept(@RequestHeader("Authorization") String token,
                                 @PathVariable Long requestId) {
        Long me = uid(token);
        FriendRequest req = friendRequestRepository.findById(requestId).orElse(null);
        if (req == null) return ApiResponse.fail(404, "申请不存在");
        if (!req.getReceiverId().equals(me)) return ApiResponse.fail(403, "无权操作");
        req.setStatus("accepted");
        friendRequestRepository.save(req);
        User sender = userRepository.findById(req.getSenderId()).orElse(null);
        notificationService.createNotification(req.getSenderId(), "friend_accepted",
                (userRepository.findById(me).map(User::getUsername).orElse("用户")) + " 已接受你的好友申请", null);
        return ApiResponse.success("已接受");
    }

    // 拒绝好友申请
    @PutMapping("/request/{requestId}/reject")
    public ApiResponse<?> reject(@RequestHeader("Authorization") String token,
                                 @PathVariable Long requestId) {
        Long me = uid(token);
        FriendRequest req = friendRequestRepository.findById(requestId).orElse(null);
        if (req == null) return ApiResponse.fail(404, "申请不存在");
        if (!req.getReceiverId().equals(me)) return ApiResponse.fail(403, "无权操作");
        req.setStatus("rejected");
        friendRequestRepository.save(req);
        return ApiResponse.success("已拒绝");
    }

    // 删除好友
    @DeleteMapping("/{userId}")
    public ApiResponse<?> removeFriend(@RequestHeader("Authorization") String token,
                                       @PathVariable Long userId) {
        Long me = uid(token);
        friendRequestRepository.findBySenderIdAndReceiverId(me, userId).ifPresent(friendRequestRepository::delete);
        friendRequestRepository.findBySenderIdAndReceiverId(userId, me).ifPresent(friendRequestRepository::delete);
        return ApiResponse.success("已删除");
    }

    // 好友列表
    @GetMapping
    public ApiResponse<?> friendList(@RequestHeader("Authorization") String token) {
        Long me = uid(token);
        List<FriendRequest> accepted = friendRequestRepository.findAcceptedFriends(me);
        List<Map<String, Object>> result = new ArrayList<>();
        for (FriendRequest f : accepted) {
            Long friendId = f.getSenderId().equals(me) ? f.getReceiverId() : f.getSenderId();
            User u = userRepository.findById(friendId).orElse(null);
            if (u == null) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("userId", u.getId());
            m.put("username", u.getUsername());
            m.put("avatar", u.getAvatar());
            m.put("nickname", u.getNickname());
            result.add(m);
        }
        return ApiResponse.success(result);
    }

    // 收到的申请（待处理）
    @GetMapping("/requests/pending")
    public ApiResponse<?> pendingRequests(@RequestHeader("Authorization") String token) {
        Long me = uid(token);
        List<FriendRequest> pending = friendRequestRepository.findByReceiverIdOrderByCreatedAtDesc(me)
                .stream().filter(r -> "pending".equals(r.getStatus())).collect(Collectors.toList());
        List<Map<String, Object>> result = new ArrayList<>();
        for (FriendRequest r : pending) {
            User u = userRepository.findById(r.getSenderId()).orElse(null);
            if (u == null) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("requestId", r.getId());
            m.put("userId", u.getId());
            m.put("username", u.getUsername());
            m.put("avatar", u.getAvatar());
            m.put("createdAt", r.getCreatedAt());
            result.add(m);
        }
        return ApiResponse.success(result);
    }

    // 检查是否好友
    @GetMapping("/check/{userId}")
    public ApiResponse<?> check(@RequestHeader("Authorization") String token,
                                @PathVariable Long userId) {
        Long me = uid(token);
        Optional<FriendRequest> f1 = friendRequestRepository.findBySenderIdAndReceiverId(me, userId);
        Optional<FriendRequest> f2 = friendRequestRepository.findBySenderIdAndReceiverId(userId, me);
        String status = "none";
        if (f1.isPresent()) status = f1.get().getStatus().equals("accepted") ? "friend" : f1.get().getStatus();
        else if (f2.isPresent()) status = f2.get().getStatus().equals("accepted") ? "friend" : "received";
        return ApiResponse.success(status);
    }

    // 待处理请求数
    @GetMapping("/requests/count")
    public ApiResponse<?> count(@RequestHeader("Authorization") String token) {
        return ApiResponse.success(friendRequestRepository.countByReceiverIdAndStatus(uid(token), "pending"));
    }
}
