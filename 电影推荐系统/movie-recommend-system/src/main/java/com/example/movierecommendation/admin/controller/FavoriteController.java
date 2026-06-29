package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.Favorite;
import com.example.movierecommendation.admin.service.FavoriteService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/favorites")
public class FavoriteController {

    @Autowired
    private FavoriteService favoriteService;

    @PostMapping("/add")
    public Map<String, Object> addFavorite(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        try {
            Long userId = Long.valueOf(params.get("userId").toString());
            Integer movieId = Integer.valueOf(params.get("movieId").toString());
            String favoriteName = params.get("favoriteName") != null ? 
                params.get("favoriteName").toString() : "默认收藏";
            boolean success = favoriteService.addFavorite(userId, movieId, favoriteName);
            if (success) {
                result.put("code", 200);
                result.put("message", "收藏成功");
            } else {
                result.put("code", 400);
                result.put("message", "该电影已在收藏列表中");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "收藏失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/remove")
    public Map<String, Object> removeFavorite(@RequestParam Long userId, @RequestParam Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = favoriteService.removeFavorite(userId, movieId);
            if (success) {
                result.put("code", 200);
                result.put("message", "取消收藏成功");
            } else {
                result.put("code", 400);
                result.put("message", "取消收藏失败，记录不存在");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "取消收藏失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/user/{userId}")
    public Map<String, Object> getUserFavorites(@PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Favorite> favorites = favoriteService.getUserFavorites(userId);
            result.put("code", 200);
            result.put("data", favorites);
            result.put("count", favorites.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取收藏列表失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/user/{userId}/byname")
    public Map<String, Object> getUserFavoritesByName(@PathVariable Long userId, 
                                                      @RequestParam String favoriteName) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Favorite> favorites = favoriteService.getUserFavoritesByName(userId, favoriteName);
            result.put("code", 200);
            result.put("data", favorites);
            result.put("count", favorites.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取收藏列表失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/check")
    public Map<String, Object> checkFavorite(@RequestParam Long userId, @RequestParam Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean isFavorite = favoriteService.isFavorite(userId, movieId);
            result.put("code", 200);
            result.put("isFavorite", isFavorite);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "检查收藏状态失败: " + e.getMessage());
        }
        return result;
    }

    @PutMapping("/update")
    public Map<String, Object> updateFavoriteName(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        try {
            Long favoriteId = Long.valueOf(params.get("favoriteId").toString());
            String newFavoriteName = params.get("favoriteName").toString();
            boolean success = favoriteService.updateFavoriteName(favoriteId, newFavoriteName);
            if (success) {
                result.put("code", 200);
                result.put("message", "更新收藏名称成功");
            } else {
                result.put("code", 400);
                result.put("message", "更新收藏名称失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新收藏名称失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/count/{userId}")
    public Map<String, Object> getUserFavoriteCount(@PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            int count = favoriteService.getUserFavoriteCount(userId);
            result.put("code", 200);
            result.put("count", count);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取收藏数量失败: " + e.getMessage());
        }
        return result;
    }
}
