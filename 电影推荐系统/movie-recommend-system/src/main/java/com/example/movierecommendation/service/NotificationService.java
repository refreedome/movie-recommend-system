package com.example.movierecommendation.service;

import com.example.movierecommendation.model.Notification;
import java.util.List;

public interface NotificationService {
    List<Notification> getUserNotifications(Long userId);
    long getUnreadCount(Long userId);
    Notification markAsRead(Long notificationId);
    int markAllAsRead(Long userId);
    Notification createNotification(Long userId, String type, String content, Long relatedId);
}
