package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.service.NotificationService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/notifications")
public class NotificationController {

    @Autowired
    private NotificationService notificationService;
    @Autowired
    private JwtUtil jwtUtil;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @GetMapping
    public ApiResponse<?> getNotifications(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        return ApiResponse.success(notificationService.getUserNotifications(userId));
    }

    @GetMapping("/unread-count")
    public ApiResponse<?> getUnreadCount(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        return ApiResponse.success(notificationService.getUnreadCount(userId));
    }

    @PutMapping("/{id}/read")
    public ApiResponse<?> markAsRead(@PathVariable Long id) {
        return ApiResponse.success(notificationService.markAsRead(id));
    }

    @PutMapping("/read-all")
    public ApiResponse<?> markAllAsRead(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        int count = notificationService.markAllAsRead(userId);
        return ApiResponse.success(count);
    }
}
