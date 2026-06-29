package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/square")
public class SquarePostController {

    @Autowired private JwtUtil jwtUtil;
    @Autowired private SquarePostRepository squarePostRepository;
    @Autowired private SquarePostCommentRepository commentRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private MovieRepository movieRepository;
    @Autowired private SocialController socialController;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    // 发帖
    @PostMapping("/posts")
    public ApiResponse<?> createPost(@RequestHeader("Authorization") String token,
                                     @RequestBody Map<String, Object> body) {
        Long userId = uid(token);
        User user = userRepository.findById(userId).orElse(null);
        SquarePost post = new SquarePost();
        post.setUserId(userId);
        post.setUsername(body.get("isAnonymous") == Boolean.TRUE ? "匿名影迷" : (user != null ? user.getUsername() : "用户"));
        post.setTitle((String) body.get("title"));
        post.setContent((String) body.get("content"));
        post.setPostType((String) body.getOrDefault("postType", "discuss"));
        post.setIsAnonymous(body.get("isAnonymous") == Boolean.TRUE);
        Object movieId = body.get("movieId");
        if (movieId instanceof Number) post.setMovieId(((Number) movieId).longValue());
        post.setLikes(0);
        post.setCommentCount(0);
        return ApiResponse.success(squarePostRepository.save(post));
    }

    // 帖子列表
    @GetMapping("/posts")
    public ApiResponse<?> listPosts(@RequestParam(defaultValue = "0") int page,
                                    @RequestParam(defaultValue = "10") int size,
                                    @RequestParam(required = false) String postType) {
        var pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createdAt"));
        var result = postType != null && !postType.isEmpty()
                ? squarePostRepository.findByPostType(postType, pageable)
                : squarePostRepository.findAllByOrderByCreatedAtDesc(pageable);
        List<Map<String, Object>> posts = new ArrayList<>();
        for (SquarePost p : result.getContent()) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", p.getId());
            m.put("userId", p.getUserId());
            m.put("username", p.getUsername());
            m.put("title", p.getTitle());
            m.put("content", p.getContent().length() > 200 ? p.getContent().substring(0, 200) + "..." : p.getContent());
            m.put("postType", p.getPostType());
            m.put("likes", p.getLikes());
            m.put("commentCount", p.getCommentCount());
            m.put("isAnonymous", p.getIsAnonymous());
            m.put("createdAt", p.getCreatedAt());
            if (p.getMovieId() != null) {
                Movie movie = movieRepository.findById(p.getMovieId()).orElse(null);
                if (movie != null) m.put("movie", Map.of("id", movie.getId(), "title", movie.getTitle(), "poster", movie.getPoster()));
            }
            posts.add(m);
        }
        Map<String, Object> resp = new HashMap<>();
        resp.put("posts", posts);
        resp.put("total", result.getTotalElements());
        resp.put("hasMore", result.hasNext());
        return ApiResponse.success(resp);
    }

    // 帖子详情
    @GetMapping("/posts/{postId}")
    public ApiResponse<?> postDetail(@PathVariable Long postId) {
        SquarePost post = squarePostRepository.findById(postId).orElse(null);
        if (post == null) return ApiResponse.fail(404, "帖子不存在");
        Map<String, Object> m = new HashMap<>();
        m.put("id", post.getId());
        m.put("userId", post.getUserId());
        m.put("username", post.getUsername());
        m.put("title", post.getTitle());
        m.put("content", post.getContent());
        m.put("postType", post.getPostType());
        m.put("likes", post.getLikes());
        m.put("commentCount", post.getCommentCount());
        m.put("isAnonymous", post.getIsAnonymous());
        m.put("createdAt", post.getCreatedAt());
        if (post.getMovieId() != null) {
            Movie movie = movieRepository.findById(post.getMovieId()).orElse(null);
            if (movie != null) m.put("movie", Map.of("id", movie.getId(), "title", movie.getTitle(), "poster", movie.getPoster(), "rating", movie.getRating()));
        }
        List<SquarePostComment> comments = commentRepository.findByPostIdOrderByCreatedAtAsc(postId);
        m.put("comments", comments);
        return ApiResponse.success(m);
    }

    // 点赞帖子
    @PostMapping("/posts/{postId}/like")
    public ApiResponse<?> likePost(@PathVariable Long postId) {
        SquarePost post = squarePostRepository.findById(postId).orElse(null);
        if (post == null) return ApiResponse.fail(404, "帖子不存在");
        post.setLikes((post.getLikes() == null ? 0 : post.getLikes()) + 1);
        squarePostRepository.save(post);
        return ApiResponse.success(post.getLikes());
    }

    // 评论帖子
    @PostMapping("/posts/{postId}/comments")
    public ApiResponse<?> comment(@RequestHeader("Authorization") String token,
                                  @PathVariable Long postId,
                                  @RequestBody Map<String, Object> body) {
        Long userId = uid(token);
        User user = userRepository.findById(userId).orElse(null);
        SquarePostComment c = new SquarePostComment();
        c.setPostId(postId);
        c.setUserId(userId);
        c.setUsername(body.get("isAnonymous") == Boolean.TRUE ? "匿名影迷" : (user != null ? user.getUsername() : "用户"));
        c.setContent((String) body.get("content"));
        commentRepository.save(c);
        SquarePost post = squarePostRepository.findById(postId).orElse(null);
        if (post != null) {
            post.setCommentCount((int) commentRepository.countByPostId(postId));
            squarePostRepository.save(post);
        }
        return ApiResponse.success(c);
    }
}
