package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.service.NotificationService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/messages")
public class MessageController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private MessageRepository messageRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private MovieListRepository movieListRepository;
    @Autowired private NotificationService notificationService;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    // 发送私信
    @PostMapping
    public ApiResponse<?> send(@RequestHeader("Authorization") String token,
                               @RequestBody Map<String, Object> body) {
        Long senderId = uid(token);
        Long receiverId = body.get("receiverId") instanceof Number ? ((Number) body.get("receiverId")).longValue() : null;
        String content = (String) body.get("content");
        Long shareListId = body.get("shareListId") instanceof Number ? ((Number) body.get("shareListId")).longValue() : null;

        if (receiverId == null || content == null || content.trim().isEmpty())
            return ApiResponse.fail(400, "收件人和内容不能为空");
        if (senderId.equals(receiverId)) return ApiResponse.fail(400, "不能给自己发消息");

        Message msg = new Message();
        msg.setSenderId(senderId);
        msg.setReceiverId(receiverId);
        msg.setContent(content);
        msg.setShareListId(shareListId);
        msg.setIsRead(false);
        messageRepository.save(msg);

        // 通知收件人
        User sender = userRepository.findById(senderId).orElse(null);
        String senderName = sender != null ? sender.getUsername() : "用户";
        notificationService.createNotification(receiverId, "message",
                senderName + " 给你发了一条私信" + (shareListId != null ? "（包含影单分享）" : ""), null);

        return ApiResponse.success(msg);
    }

    // 获取与某用户的对话
    @GetMapping("/conversation/{userId}")
    public ApiResponse<?> getConversation(@RequestHeader("Authorization") String token,
                                          @PathVariable Long userId) {
        Long me = uid(token);
        List<Message> msgs = messageRepository.findConversation(me, userId);
        if (msgs == null) msgs = Collections.emptyList();
        // 逐条标记已读
        for (Message msg : msgs) {
            if (Boolean.FALSE.equals(msg.getIsRead()) && msg.getReceiverId().equals(me)) {
                msg.setIsRead(true);
                messageRepository.save(msg);
            }
        }
        User other = userRepository.findById(userId).orElse(null);
        List<Map<String, Object>> result = new ArrayList<>();
        for (Message msg : msgs) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", msg.getId());
            item.put("senderId", msg.getSenderId());
            item.put("receiverId", msg.getReceiverId());
            item.put("content", msg.getContent());
            item.put("isRead", msg.getIsRead());
            item.put("shareListId", msg.getShareListId());
            item.put("createdAt", msg.getCreatedAt());
            result.add(item);
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("messages", result);
        if (other != null) {
            Map<String, Object> ou = new HashMap<>();
            ou.put("id", other.getId());
            ou.put("username", other.getUsername());
            ou.put("avatar", other.getAvatar());
            resp.put("otherUser", ou);
        } else {
            resp.put("otherUser", null);
        }
        return ApiResponse.success(resp);
    }

    // 获取对话列表
    @GetMapping("/conversations")
    public ApiResponse<?> getConversations(@RequestHeader("Authorization") String token) {
        Long me = uid(token);
        List<Message> latest = messageRepository.findLatestConversations(me);
        Set<Long> seen = new HashSet<>();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Message m : latest) {
            Long otherId = m.getSenderId().equals(me) ? m.getReceiverId() : m.getSenderId();
            if (seen.contains(otherId)) continue;
            seen.add(otherId);
            User other = userRepository.findById(otherId).orElse(null);
            Map<String, Object> item = new HashMap<>();
            item.put("userId", otherId);
            item.put("username", other != null ? other.getUsername() : "未知用户");
            item.put("avatar", other != null ? other.getAvatar() : null);
            item.put("lastMessage", m.getContent().length() > 50 ? m.getContent().substring(0, 50) + "..." : m.getContent());
            item.put("lastTime", m.getCreatedAt());
            item.put("unread", !m.getIsRead() && m.getReceiverId().equals(me));
            result.add(item);
        }
        return ApiResponse.success(result);
    }

    // 未读消息总数
    @GetMapping("/unread")
    public ApiResponse<?> unreadCount(@RequestHeader("Authorization") String token) {
        return ApiResponse.success(messageRepository.countUnread(uid(token)));
    }
}
