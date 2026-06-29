package com.example.movierecommendation.controller;

import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.event.EventListener;
import org.springframework.messaging.handler.annotation.DestinationVariable;
import org.springframework.messaging.handler.annotation.MessageMapping;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.messaging.simp.stomp.StompHeaderAccessor;
import org.springframework.stereotype.Controller;
import org.springframework.web.socket.messaging.SessionDisconnectEvent;
import org.springframework.web.socket.messaging.SessionConnectEvent;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

@Controller
public class CollaborativeController {

    @Autowired
    private SimpMessagingTemplate messagingTemplate;
    @Autowired
    private MovieListItemRepository movieListItemRepository;
    @Autowired
    private MovieListCommentRepository movieListCommentRepository;
    @Autowired
    private MovieListRepository movieListRepository;
    @Autowired
    private MovieRepository movieRepository;
    @Autowired
    private UserRepository userRepository;

    // 在线状态：listId -> { sessionId -> { userId, username } }
    private final ConcurrentHashMap<Long, ConcurrentHashMap<String, Map<String, Object>>> onlineUsers = new ConcurrentHashMap<>();

    // 每个影单的版本号，用于冲突检测
    private final ConcurrentHashMap<Long, Long> listVersions = new ConcurrentHashMap<>();

    // 连接建立时不需要特殊处理，用户通过 join 消息注册
    @EventListener
    public void handleDisconnect(SessionDisconnectEvent event) {
        StompHeaderAccessor accessor = StompHeaderAccessor.wrap(event.getMessage());
        String sessionId = accessor.getSessionId();
        // 从所有影单中移除该 session
        for (Map.Entry<Long, ConcurrentHashMap<String, Map<String, Object>>> entry : onlineUsers.entrySet()) {
            Long listId = entry.getKey();
            ConcurrentHashMap<String, Map<String, Object>> sessions = entry.getValue();
            Map<String, Object> removed = sessions.remove(sessionId);
            if (removed != null) {
                broadcastOnlineUsers(listId);
            }
        }
    }

    // 用户加入影单协同编辑
    @MessageMapping("/list/{listId}/join")
    public void joinList(@DestinationVariable Long listId, @Payload Map<String, Object> payload,
                         StompHeaderAccessor accessor) {
        String sessionId = accessor.getSessionId();
        Long userId = ((Number) payload.get("userId")).longValue();
        String username = (String) payload.get("username");

        onlineUsers.computeIfAbsent(listId, k -> new ConcurrentHashMap<>())
                .put(sessionId, Map.of("userId", userId, "username", username));

        broadcastOnlineUsers(listId);
    }

    // 用户离开影单协同编辑
    @MessageMapping("/list/{listId}/leave")
    public void leaveList(@DestinationVariable Long listId, StompHeaderAccessor accessor) {
        String sessionId = accessor.getSessionId();
        ConcurrentHashMap<String, Map<String, Object>> sessions = onlineUsers.get(listId);
        if (sessions != null) {
            sessions.remove(sessionId);
            broadcastOnlineUsers(listId);
        }
    }

    private void broadcastOnlineUsers(Long listId) {
        ConcurrentHashMap<String, Map<String, Object>> sessions = onlineUsers.get(listId);
        Set<Map<String, Object>> users = new HashSet<>();
        if (sessions != null) {
            for (Map<String, Object> user : sessions.values()) {
                users.add(user);
            }
        }
        messagingTemplate.convertAndSend("/topic/list/" + listId,
                Map.of("type", "online", "onlineCount", users.size(), "onlineUsers", new ArrayList<>(users)));
    }

    /**
     * 实时排序：成员拖拽排序后广播给其他成员（带冲突检测）
     * 消息格式：{ "itemOrders": [{ "itemId": 1, "sortOrder": 0 }, ...], "version": 123 }
     */
    @MessageMapping("/list/{listId}/sort")
    public void sortItems(@DestinationVariable Long listId, @Payload Map<String, Object> payload) {
        // 冲突检测
        Long clientVersion = payload.containsKey("version") ? ((Number) payload.get("version")).longValue() : null;
        Long serverVersion = listVersions.getOrDefault(listId, 0L);
        if (clientVersion != null && clientVersion < serverVersion) {
            // 版本过期，通知客户端冲突
            messagingTemplate.convertAndSend("/topic/list/" + listId,
                    Map.of("type", "conflict", "message", "数据已被其他用户更新，请刷新页面获取最新数据"));
            return;
        }

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> itemOrders = (List<Map<String, Object>>) payload.get("itemOrders");
        if (itemOrders != null) {
            for (Map<String, Object> order : itemOrders) {
                Long itemId = ((Number) order.get("itemId")).longValue();
                Integer sortOrder = ((Number) order.get("sortOrder")).intValue();
                MovieListItem item = movieListItemRepository.findById(itemId).orElse(null);
                if (item != null) {
                    item.setSortOrder(sortOrder);
                    movieListItemRepository.save(item);
                }
            }
        }
        // 更新版本号
        long newVersion = serverVersion + 1;
        listVersions.put(listId, newVersion);
        // 广播排序变更
        messagingTemplate.convertAndSend("/topic/list/" + listId,
                Map.of("type", "sort", "version", newVersion, "itemOrders", itemOrders != null ? itemOrders : List.of()));
    }

    /**
     * 实时添加电影
     */
    @MessageMapping("/list/{listId}/add")
    public void addItem(@DestinationVariable Long listId, @Payload Map<String, Object> payload) {
        Long movieId = ((Number) payload.get("movieId")).longValue();
        int nextOrder = movieListItemRepository.findByListIdOrderBySortOrderAsc(listId).size() + 1;
        MovieListItem item = new MovieListItem();
        item.setListId(listId);
        item.setMovieId(movieId);
        item.setSortOrder(nextOrder);
        movieListItemRepository.save(item);

        Movie movie = movieRepository.findById(movieId).orElse(null);
        long newVersion = listVersions.getOrDefault(listId, 0L) + 1;
        listVersions.put(listId, newVersion);
        messagingTemplate.convertAndSend("/topic/list/" + listId,
                Map.of("type", "add", "version", newVersion, "itemId", item.getId(), "movieId", movieId,
                        "movie", movie, "sortOrder", nextOrder));
    }

    /**
     * 实时删除电影
     */
    @MessageMapping("/list/{listId}/remove")
    public void removeItem(@DestinationVariable Long listId, @Payload Map<String, Object> payload) {
        Long itemId = ((Number) payload.get("itemId")).longValue();
        movieListItemRepository.deleteById(itemId);
        long newVersion = listVersions.getOrDefault(listId, 0L) + 1;
        listVersions.put(listId, newVersion);
        messagingTemplate.convertAndSend("/topic/list/" + listId,
                Map.of("type", "remove", "version", newVersion, "itemId", itemId));
    }

    /**
     * 实时评论
     */
    @MessageMapping("/list/{listId}/comment")
    public void addComment(@DestinationVariable Long listId, @Payload Map<String, Object> payload) {
        Long userId = ((Number) payload.get("userId")).longValue();
        String content = (String) payload.get("content");
        User user = userRepository.findById(userId).orElse(null);
        MovieListComment c = new MovieListComment();
        c.setListId(listId);
        c.setUserId(userId);
        c.setUsername(user == null ? "匿名用户" : user.getUsername());
        c.setContent(content);
        movieListCommentRepository.save(c);

        long newVersion = listVersions.getOrDefault(listId, 0L) + 1;
        listVersions.put(listId, newVersion);
        messagingTemplate.convertAndSend("/topic/list/" + listId,
                Map.of("type", "comment", "version", newVersion, "commentId", c.getId(),
                        "userId", userId, "username", c.getUsername(),
                        "content", content, "createdAt", c.getCreatedAt()));
    }
}
