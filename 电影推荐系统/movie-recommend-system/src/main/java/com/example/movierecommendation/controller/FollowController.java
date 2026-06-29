package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/follow")
public class FollowController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private UserFollowRepository userFollowRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private UserBehaviorRepository userBehaviorRepository;
    @Autowired private MovieRepository movieRepository;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @PostMapping("/{followeeId}")
    public ApiResponse<?> follow(@RequestHeader("Authorization") String token,
                                 @PathVariable Long followeeId) {
        Long followerId = uid(token);
        if (followerId.equals(followeeId)) return ApiResponse.fail(400, "不能关注自己");
        if (userFollowRepository.existsByFollowerIdAndFolloweeId(followerId, followeeId))
            return ApiResponse.fail(400, "已关注");
        UserFollow f = new UserFollow();
        f.setFollowerId(followerId);
        f.setFolloweeId(followeeId);
        userFollowRepository.save(f);
        return ApiResponse.success("关注成功");
    }

    @DeleteMapping("/{followeeId}")
    public ApiResponse<?> unfollow(@RequestHeader("Authorization") String token,
                                   @PathVariable Long followeeId) {
        Long followerId = uid(token);
        userFollowRepository.deleteByFollowerIdAndFolloweeId(followerId, followeeId);
        return ApiResponse.success("已取消关注");
    }

    @GetMapping("/check/{userId}")
    public ApiResponse<?> check(@RequestHeader("Authorization") String token,
                                @PathVariable Long userId) {
        Long me = uid(token);
        return ApiResponse.success(userFollowRepository.existsByFollowerIdAndFolloweeId(me, userId));
    }

    @GetMapping("/{userId}/followers")
    public ApiResponse<?> followers(@PathVariable Long userId) {
        List<UserFollow> list = userFollowRepository.findByFolloweeId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (UserFollow f : list) {
            User u = userRepository.findById(f.getFollowerId()).orElse(null);
            if (u == null) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("userId", u.getId());
            m.put("username", u.getUsername());
            m.put("avatar", u.getAvatar());
            m.put("nickname", u.getNickname());
            m.put("isFollowing", userFollowRepository.existsByFollowerIdAndFolloweeId(userId, f.getFollowerId()));
            result.add(m);
        }
        return ApiResponse.success(result);
    }

    @GetMapping("/{userId}/following")
    public ApiResponse<?> following(@PathVariable Long userId) {
        List<UserFollow> list = userFollowRepository.findByFollowerId(userId);
        List<Map<String, Object>> result = new ArrayList<>();
        for (UserFollow f : list) {
            User u = userRepository.findById(f.getFolloweeId()).orElse(null);
            if (u == null) continue;
            Map<String, Object> m = new HashMap<>();
            m.put("userId", u.getId());
            m.put("username", u.getUsername());
            m.put("avatar", u.getAvatar());
            m.put("nickname", u.getNickname());
            m.put("isFollowing", true);
            result.add(m);
        }
        return ApiResponse.success(result);
    }

    @GetMapping("/counts/{userId}")
    public ApiResponse<?> counts(@PathVariable Long userId) {
        Map<String, Long> m = new HashMap<>();
        m.put("followers", userFollowRepository.countByFolloweeId(userId));
        m.put("following", userFollowRepository.countByFollowerId(userId));
        return ApiResponse.success(m);
    }
}
