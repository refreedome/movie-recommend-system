package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.Comment;
import com.example.movierecommendation.admin.service.CommentService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/comments")
public class CommentController {

    @Autowired
    private CommentService commentService;

    @PostMapping("/add")
    public Map<String, Object> addOrUpdateComment(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        try {
            Long userId = Long.valueOf(params.get("userId").toString());
            Integer movieId = Integer.valueOf(params.get("movieId").toString());
            String content = params.get("content").toString();
            boolean success = commentService.addOrUpdateComment(userId, movieId, content);
            if (success) {
                result.put("code", 200);
                result.put("message", "评论成功");
            } else {
                result.put("code", 400);
                result.put("message", "评论失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "评论失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/delete/{id}")
    public Map<String, Object> deleteComment(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = commentService.deleteComment(id);
            if (success) {
                result.put("code", 200);
                result.put("message", "删除评论成功");
            } else {
                result.put("code", 400);
                result.put("message", "删除评论失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "删除评论失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/delete")
    public Map<String, Object> deleteCommentByUserAndMovie(@RequestParam Long userId, 
                                                            @RequestParam Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean success = commentService.deleteCommentByUserAndMovie(userId, movieId);
            if (success) {
                result.put("code", 200);
                result.put("message", "删除评论成功");
            } else {
                result.put("code", 400);
                result.put("message", "删除评论失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "删除评论失败: " + e.getMessage());
        }
        return result;
    }

    @PutMapping("/update")
    public Map<String, Object> updateComment(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        try {
            Long commentId = Long.valueOf(params.get("commentId").toString());
            String content = params.get("content").toString();
            boolean success = commentService.updateComment(commentId, content);
            if (success) {
                result.put("code", 200);
                result.put("message", "更新评论成功");
            } else {
                result.put("code", 400);
                result.put("message", "更新评论失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/{id}")
    public Map<String, Object> getCommentById(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            Comment comment = commentService.getCommentById(id);
            if (comment != null) {
                result.put("code", 200);
                result.put("data", comment);
            } else {
                result.put("code", 404);
                result.put("message", "评论不存在");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/user/{userId}")
    public Map<String, Object> getUserComments(@PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Comment> comments = commentService.getUserComments(userId);
            result.put("code", 200);
            result.put("data", comments);
            result.put("count", comments.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取用户评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/movie/{movieId}")
    public Map<String, Object> getMovieComments(@PathVariable Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Comment> comments = commentService.getMovieComments(movieId);
            result.put("code", 200);
            result.put("data", comments);
            result.put("count", comments.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取电影评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/movie/by-title")
    public Map<String, Object> getMovieCommentsByTitle(@RequestParam String title) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Comment> comments = commentService.getMovieCommentsByTitle(title);
            result.put("code", 200);
            result.put("data", comments);
            result.put("count", comments.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取电影评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/user/{userId}/movie/{movieId}")
    public Map<String, Object> getUserCommentForMovie(@PathVariable Long userId, 
                                                       @PathVariable Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Comment comment = commentService.getUserCommentForMovie(userId, movieId);
            if (comment != null) {
                result.put("code", 200);
                result.put("data", comment);
            } else {
                result.put("code", 404);
                result.put("message", "暂无评论");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/check")
    public Map<String, Object> checkComment(@RequestParam Long userId, @RequestParam Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean hasCommented = commentService.hasCommented(userId, movieId);
            result.put("code", 200);
            result.put("hasCommented", hasCommented);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "检查评论状态失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/movie/{movieId}/stats")
    public Map<String, Object> getMovieCommentStats(@PathVariable Integer movieId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> stats = commentService.getMovieCommentStats(movieId);
            result.put("code", 200);
            result.put("data", stats);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取统计信息失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/user/{userId}/stats")
    public Map<String, Object> getUserCommentStats(@PathVariable Long userId) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> stats = commentService.getUserCommentStats(userId);
            result.put("code", 200);
            result.put("data", stats);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取统计信息失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/movie/{movieId}/page")
    public Map<String, Object> getMovieCommentsWithPagination(@PathVariable Integer movieId,
                                                               @RequestParam(defaultValue = "1") int page,
                                                               @RequestParam(defaultValue = "10") int pageSize) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Comment> comments = commentService.getMovieCommentsWithPagination(movieId, page, pageSize);
            result.put("code", 200);
            result.put("data", comments);
            result.put("page", page);
            result.put("pageSize", pageSize);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取评论列表失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/search")
    public Map<String, Object> searchComments(@RequestParam String keyword) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Comment> comments = commentService.searchComments(keyword);
            result.put("code", 200);
            result.put("data", comments);
            result.put("count", comments.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "搜索评论失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/stats")
    public Map<String, Object> getCommentStats() {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> totalStats = commentService.getTotalCommentStats();
            Map<String, Object> userStats = commentService.getActiveUserCount();
            Map<String, Object> movieStats = commentService.getCommentedMovieCount();
            
            Map<String, Object> stats = new HashMap<>();
            stats.put("totalComments", totalStats.get("total_comments"));
            stats.put("activeUsers", userStats.get("active_users"));
            stats.put("commentedMovies", movieStats.get("commented_movies"));
            
            result.put("code", 200);
            result.put("data", stats);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取统计数据失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/recent/last-7-days")
    public Map<String, Object> getRecentCommentsLast7Days() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Comment> comments = commentService.getRecentCommentsLast7Days();
            result.put("code", 200);
            result.put("data", comments);
            result.put("count", comments.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取最近评论失败: " + e.getMessage());
        }
        return result;
    }
}
