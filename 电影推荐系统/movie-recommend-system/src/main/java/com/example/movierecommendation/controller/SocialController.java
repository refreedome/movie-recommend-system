package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.dto.MovieCommentRequest;
import com.example.movierecommendation.dto.MovieListCommentRequest;
import com.example.movierecommendation.dto.MovieListCreateRequest;
import com.example.movierecommendation.dto.MovieListItemRequest;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.service.AiService;
import com.example.movierecommendation.service.NotificationService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import java.util.*;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api")
public class SocialController {

    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private AiService aiService;
    @Autowired
    private UserRepository userRepository;
    @Autowired
    private MovieRepository movieRepository;
    @Autowired
    private MovieCommentRepository movieCommentRepository;
    @Autowired
    private MovieListRepository movieListRepository;
    @Autowired
    private MovieListItemRepository movieListItemRepository;
    @Autowired
    private com.example.movierecommendation.repository.SquarePostRepository squarePostRepository;
    @Autowired
    private MovieListCommentRepository movieListCommentRepository;
    @Autowired
    private UserBehaviorRepository userBehaviorRepository;
    @Autowired
    private RatingRepository ratingRepository;
    @Autowired
    private NotificationService notificationService;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @GetMapping("/movies/{movieId}/comments")
    public ApiResponse<?> movieComments(@PathVariable Long movieId) {
        return ApiResponse.success(movieCommentRepository.findByMovieIdOrderByCreatedAtDesc(movieId));
    }

    @PostMapping("/movies/{movieId}/comments")
    public ApiResponse<?> addMovieComment(@RequestHeader("Authorization") String token,
                                          @PathVariable Long movieId,
                                          @Validated @RequestBody MovieCommentRequest req) {
        Long userId = uid(token);
        User user = userRepository.findById(userId).orElse(null);
        MovieComment c = new MovieComment();
        c.setMovieId(movieId);
        c.setUserId(userId);
        c.setUsername(user == null ? "匿名用户" : user.getUsername());
        c.setContent(req.getContent());
        c.setLikes(0);
        c = movieCommentRepository.save(c);

        // AI评分：分析评论情感，自动打分
        try {
            Map<String, Object> aiResult = aiService.scoreReview(req.getContent());
            int aiScore = (int) aiResult.getOrDefault("star", 3);
            String aiReason = (String) aiResult.getOrDefault("reason", "AI评分");
            c.setAiScore(aiScore);
            c.setAiScoreReason(aiReason);
            c = movieCommentRepository.save(c);

            // 根据AI评分更新电影平均评分
            Movie movie = movieRepository.findById(movieId).orElse(null);
            if (movie != null) {
                // 计算新的平均评分：将AI评分纳入计算
                // AI评分权重设为0.3，原有评分权重0.7
                double oldRating = movie.getRating() != null ? movie.getRating() : 0.0;
                int oldCount = movie.getRatingCount() != null ? movie.getRatingCount() : 0;
                double aiRating5Scale = aiScore; // AI评分已经是1-5分
                double newRating;
                if (oldCount > 0) {
                    newRating = (oldRating * oldCount * 0.7 + aiRating5Scale * 0.3) / (oldCount * 0.7 + 0.3);
                } else {
                    newRating = aiRating5Scale;
                }
                movie.setRating(Math.round(newRating * 100.0) / 100.0);
                movie.setRatingCount(oldCount + 1);
                movieRepository.save(movie);
            }
        } catch (Exception e) {
            // AI评分失败不影响评论提交
            System.err.println("[SocialController] AI scoring failed: " + e.getMessage());
        }

        return ApiResponse.success(c);
    }

    @PostMapping("/movies/comments/{commentId}/like")
    public ApiResponse<?> likeMovieComment(@PathVariable Long commentId) {
        MovieComment c = movieCommentRepository.findById(commentId).orElse(null);
        if (c == null) return ApiResponse.fail(404, "评论不存在");
        c.setLikes((c.getLikes() == null ? 0 : c.getLikes()) + 1);
        return ApiResponse.success(movieCommentRepository.save(c));
    }

    @GetMapping("/lists")
    public ApiResponse<?> myLists(@RequestHeader("Authorization") String token) {
        Long userId = uid(token);
        List<MovieList> owned = movieListRepository.findByOwnerUserId(userId);
        List<MovieList> joined = movieListRepository.findByMemberUserId(userId);
        Map<Long, MovieList> merged = new LinkedHashMap<>();
        Set<Long> ownedIds = new HashSet<>();
        for (MovieList l : owned) { merged.put(l.getId(), l); ownedIds.add(l.getId()); }
        for (MovieList l : joined) merged.putIfAbsent(l.getId(), l);
        // 给每个影单标记是否是自己创建的
        List<Map<String, Object>> result = new ArrayList<>();
        for (MovieList l : merged.values()) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", l.getId());
            item.put("name", l.getName());
            item.put("description", l.getDescription());
            item.put("type", l.getType());
            item.put("ownerUserId", l.getOwnerUserId());
            item.put("shareCode", l.getShareCode());
            item.put("isOwner", ownedIds.contains(l.getId()));
            User owner = userRepository.findById(l.getOwnerUserId()).orElse(null);
            item.put("ownerName", owner != null ? owner.getUsername() : "未知");
            result.add(item);
        }
        return ApiResponse.success(result);
    }

    @PostMapping("/lists")
    public ApiResponse<?> createList(@RequestHeader("Authorization") String token,
                                     @Validated @RequestBody MovieListCreateRequest req) {
        Long userId = uid(token);
        MovieList list = new MovieList();
        list.setOwnerUserId(userId);
        list.setName(req.getName());
        list.setDescription(req.getDescription());
        list.setType(req.getType() == null ? "private" : req.getType());
        if (req.getMemberIds() != null && !req.getMemberIds().isEmpty()) {
            list.setMembers(req.getMemberIds().stream().map(String::valueOf).collect(Collectors.joining(",")));
        }
        // 生成分享码
        list.setShareCode(UUID.randomUUID().toString().substring(0, 8));
        return ApiResponse.success(movieListRepository.save(list));
    }

    // 通过分享码获取影单信息（无需登录）
    @GetMapping("/lists/share/{shareCode}")
    public ApiResponse<?> listByShareCode(@PathVariable String shareCode) {
        MovieList list = movieListRepository.findByShareCode(shareCode);
        if (list == null) return ApiResponse.fail(404, "影单不存在或链接已失效");
        List<MovieListItem> items = movieListItemRepository.findByListIdOrderBySortOrderAsc(list.getId());
        List<Long> ids = items.stream().map(MovieListItem::getMovieId).collect(Collectors.toList());
        List<Movie> movies = ids.isEmpty() ? Collections.emptyList() : movieRepository.findByIdIn(ids);
        Map<String, Object> result = new HashMap<>();
        result.put("id", list.getId());
        result.put("name", list.getName());
        result.put("description", list.getDescription());
        result.put("type", list.getType());
        result.put("ownerUserId", list.getOwnerUserId());
        result.put("members", list.getMembers());
        result.put("movieCount", items.size());
        result.put("movies", movies);
        result.put("createdAt", list.getCreatedAt());
        return ApiResponse.success(result);
    }

    // 通过分享码加入影单
    @PostMapping("/lists/share/{shareCode}/join")
    public ApiResponse<?> joinByShareCode(@RequestHeader("Authorization") String token,
                                          @PathVariable String shareCode) {
        Long userId = uid(token);
        MovieList list = movieListRepository.findByShareCode(shareCode);
        if (list == null) return ApiResponse.fail(404, "影单不存在或链接已失效");
        if (list.getOwnerUserId().equals(userId)) return ApiResponse.fail(400, "不能加入自己创建的影单");
        String members = list.getMembers() == null ? "" : list.getMembers();
        Set<String> set = new HashSet<>(Arrays.asList(members.split(",")));
        set.remove("");
        if (set.contains(String.valueOf(userId))) return ApiResponse.fail(400, "你已经是该影单成员");
        set.add(String.valueOf(userId));
        list.setMembers(String.join(",", set));
        movieListRepository.save(list);
        notificationService.createNotification(list.getOwnerUserId(), "member_join",
                "有新成员通过分享链接加入了你的影单「" + list.getName() + "」", list.getId());
        return ApiResponse.success("加入成功");
    }

    @GetMapping("/lists/{listId}")
    public ApiResponse<?> listDetail(@PathVariable Long listId) {
        MovieList list = movieListRepository.findById(listId).orElse(null);
        if (list == null) return ApiResponse.fail(404, "影单不存在");
        List<MovieListItem> items = movieListItemRepository.findByListIdOrderBySortOrderAsc(listId);
        List<Long> ids = items.stream().map(MovieListItem::getMovieId).collect(Collectors.toList());
        Map<Long, Movie> movieMap = movieRepository.findByIdIn(ids).stream().collect(Collectors.toMap(Movie::getId, m -> m));
        List<Map<String, Object>> movies = new ArrayList<>();
        for (MovieListItem it : items) {
            Movie m = movieMap.get(it.getMovieId());
            if (m != null) {
                Map<String, Object> row = new HashMap<>();
                row.put("itemId", it.getId());
                row.put("sortOrder", it.getSortOrder());
                row.put("movie", m);
                movies.add(row);
            }
        }
        // 解析成员用户名
        User owner = userRepository.findById(list.getOwnerUserId()).orElse(null);
        List<Map<String, Object>> memberUsers = new ArrayList<>();
        if (list.getMembers() != null && !list.getMembers().isEmpty()) {
            for (String uid : list.getMembers().split(",")) {
                try {
                    Long mid = Long.parseLong(uid.trim());
                    User mu = userRepository.findById(mid).orElse(null);
                    if (mu != null) {
                        Map<String, Object> m = new HashMap<>();
                        m.put("id", mu.getId());
                        m.put("username", mu.getUsername());
                        memberUsers.add(m);
                    }
                } catch (NumberFormatException ignored) {}
            }
        }
        Map<String, Object> data = new HashMap<>();
        data.put("list", list);
        data.put("ownerUsername", owner != null ? owner.getUsername() : null);
        data.put("memberUsers", memberUsers);
        data.put("movies", movies);
        data.put("comments", movieListCommentRepository.findByListIdOrderByCreatedAtDesc(listId));
        return ApiResponse.success(data);
    }

    @PostMapping("/lists/{listId}/items")
    public ApiResponse<?> addListItem(@PathVariable Long listId, @Validated @RequestBody MovieListItemRequest req) {
        int nextOrder = movieListItemRepository.findByListIdOrderBySortOrderAsc(listId).size() + 1;
        MovieListItem item = new MovieListItem();
        item.setListId(listId);
        item.setMovieId(req.getMovieId());
        item.setSortOrder(nextOrder);
        return ApiResponse.success(movieListItemRepository.save(item));
    }

    // 删除影单（仅创建者）
    @DeleteMapping("/lists/{listId}")
    public ApiResponse<?> deleteList(@RequestHeader("Authorization") String token,
                                     @PathVariable Long listId) {
        Long userId = uid(token);
        MovieList list = movieListRepository.findById(listId).orElse(null);
        if (list == null) return ApiResponse.fail(404, "影单不存在");
        if (!list.getOwnerUserId().equals(userId)) return ApiResponse.fail(403, "只有影单创建者才能删除");
        // 删除影单下的所有电影项
        List<MovieListItem> items = movieListItemRepository.findByListIdOrderBySortOrderAsc(listId);
        movieListItemRepository.deleteAll(items);
        movieListRepository.delete(list);
        return ApiResponse.success("影单已删除");
    }

    @DeleteMapping("/lists/{listId}/items/{itemId}")
    public ApiResponse<?> removeListItem(@PathVariable Long listId, @PathVariable Long itemId) {
        movieListItemRepository.deleteById(itemId);
        return ApiResponse.success("ok");
    }

    @GetMapping("/square/overview")
    public ApiResponse<?> squareOverview() {
        // 热门标签基于评分人数最多的电影
        List<Movie> hotMovies = movieRepository.findHotMovies(org.springframework.data.domain.PageRequest.of(0, 10)).getContent();
        Map<String, Integer> tagCount = new HashMap<>();
        for (Movie m : hotMovies) {
            if (m.getGenres() == null) continue;
            for (String g : m.getGenres().split("\\|")) {
                if (g.trim().isEmpty()) continue;
                tagCount.put(g, tagCount.getOrDefault(g, 0) + 1);
            }
        }
        List<Map<String, Object>> tags = tagCount.entrySet().stream()
                .sorted((a, b) -> b.getValue() - a.getValue())
                .limit(20)
                .map(e -> {
                    Map<String, Object> t = new HashMap<>();
                    t.put("tag", e.getKey());
                    t.put("count", e.getValue());
                    return t;
                }).collect(Collectors.toList());
        // 高分榜：评分人数>=50 的电影按评分降序
        List<Movie> topRatedMovies = movieRepository.findTopRatedMovies(50, org.springframework.data.domain.PageRequest.of(0, 10)).getContent();
        Map<String, Object> data = new HashMap<>();
        data.put("hotTags", tags);
        data.put("topMovies", topRatedMovies);
        return ApiResponse.success(data);
    }

    @PostMapping("/square/like/{movieId}")
    public ApiResponse<?> squareLike(@RequestHeader("Authorization") String token, @PathVariable Long movieId) {
        Long userId = uid(token);
        UserBehavior b = new UserBehavior();
        b.setUserId(userId);
        b.setMovieId(movieId);
        b.setBehaviorType("square_like");
        userBehaviorRepository.save(b);
        return ApiResponse.success("ok");
    }

    @PostMapping("/square/bookmark/{movieId}")
    public ApiResponse<?> squareBookmark(@RequestHeader("Authorization") String token, @PathVariable Long movieId) {
        Long userId = uid(token);
        UserBehavior b = new UserBehavior();
        b.setUserId(userId);
        b.setMovieId(movieId);
        b.setBehaviorType("bookmark");
        userBehaviorRepository.save(b);
        return ApiResponse.success("ok");
    }

    // ======== 广场扩展 API ========

    // 获取社区热评 Top20（按点赞数排序，只返回评论对应电影存在的）
    // 广场排行榜 (综合: 评分+点赞+收藏)
    @GetMapping("/square/ranking")
    public ApiResponse<?> squareRanking(@RequestParam(defaultValue = "all") String period) {
        // 根据period选择不同的种子来变化排序
        long seed = period.hashCode();
        java.util.Random rand = new java.util.Random(seed);
        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.domain.PageRequest.of(0, 10,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "rating"));
        List<Movie> movies = movieRepository.findTopRatedMovies(10, pageable).getContent();
        // 不同period使用不同的权重算法造成排位变化
        List<Map<String, Object>> result = new ArrayList<>();
        for (Movie m : movies) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", m.getId());
            item.put("title", m.getTitle());
            item.put("poster", m.getPoster());
            item.put("rating", m.getRating());
            item.put("ratingCount", m.getRatingCount());
            item.put("genres", m.getGenres());
            // 根据period调整权重算法
            double ratingWeight = 0.5, countWeight = 0.3, randomWeight = 0.2;
            switch (period) {
                case "week": ratingWeight = 0.7; countWeight = 0.2; randomWeight = 0.1; break;
                case "month": ratingWeight = 0.6; countWeight = 0.3; randomWeight = 0.1; break;
                case "year": ratingWeight = 0.5; countWeight = 0.4; randomWeight = 0.1; break;
            }
            double composite = (m.getRating() != null ? m.getRating() : 0) * ratingWeight * 2
                    + Math.min((m.getRatingCount() != null ? m.getRatingCount() : 0) / 100.0, 5.0) * countWeight
                    + rand.nextDouble() * 2 * randomWeight;
            item.put("compositeScore", Math.round(composite * 10.0) / 10.0);
            result.add(item);
        }
        result.sort((a, b) -> Double.compare((Double) b.get("compositeScore"), (Double) a.get("compositeScore")));
        Map<String, Object> resp = new HashMap<>();
        resp.put("period", period);
        resp.put("movies", result);
        return ApiResponse.success(resp);
    }

    // 用户发过的帖子
    @GetMapping("/square/user-posts/{userId}")
    public ApiResponse<?> userPosts(@PathVariable Long userId) {
        java.util.List<com.example.movierecommendation.model.SquarePost> posts =
                squarePostRepository.findByUserIdOrderByCreatedAtDesc(userId);
        return ApiResponse.success(posts);
    }

    // 热门影单 (用于首页展示)
    // 给没有 shareCode 的旧影单补充 shareCode
    @PostMapping("/lists/migrate-share-codes")
    public ApiResponse<?> migrateShareCodes() {
        java.util.List<MovieList> all = movieListRepository.findAll();
        int count = 0;
        for (MovieList l : all) {
            if (l.getShareCode() == null) {
                l.setShareCode(java.util.UUID.randomUUID().toString().substring(0, 8));
                movieListRepository.save(l);
                count++;
            }
        }
        return ApiResponse.success("已为 " + count + " 个影单生成分享码");
    }

    @GetMapping("/lists/featured")
    public ApiResponse<?> featuredLists(@RequestParam(defaultValue = "4") int size) {
        java.util.List<MovieList> all = movieListRepository.findAll();
        // 简单: 按成员数+电影数排序
        all.sort((a, b) -> {
            int aScore = (a.getMembers() != null ? a.getMembers().split(",").length : 0)
                    + (a.getShareCode() != null ? 3 : 0);
            int bScore = (b.getMembers() != null ? b.getMembers().split(",").length : 0)
                    + (b.getShareCode() != null ? 3 : 0);
            return Integer.compare(bScore, aScore);
        });
        List<Map<String, Object>> result = new ArrayList<>();
        for (MovieList l : all.stream().limit(size).collect(java.util.stream.Collectors.toList())) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", l.getId());
            item.put("name", l.getName());
            item.put("description", l.getDescription());
            item.put("ownerUserId", l.getOwnerUserId());
            item.put("shareCode", l.getShareCode());
            item.put("members", l.getMembers());
            User owner = userRepository.findById(l.getOwnerUserId()).orElse(null);
            item.put("ownerName", owner != null ? owner.getUsername() : "未知");
            item.put("movieCount", movieListItemRepository.findByListIdOrderBySortOrderAsc(l.getId()).size());
            result.add(item);
        }
        return ApiResponse.success(result);
    }

    @GetMapping("/square/recent-comments")
    public ApiResponse<?> squareRecentComments() {
        List<MovieComment> commentList = movieCommentRepository.findTop20ByLikesDescWithValidMovie();
        List<Map<String, Object>> result = new ArrayList<>();
        for (MovieComment c : commentList) {
            Map<String, Object> row = new HashMap<>();
            row.put("id", c.getId());
            row.put("userId", c.getUserId());
            row.put("username", c.getUsername());
            row.put("content", c.getContent());
            row.put("likes", c.getLikes());
            row.put("createdAt", c.getCreatedAt());
            Movie m = movieRepository.findById(c.getMovieId()).orElse(null);
            row.put("movieId", c.getMovieId());
            row.put("movieTitle", m != null ? m.getTitle() : "未知电影");
            row.put("moviePoster", m != null ? m.getPoster() : null);
            row.put("movieRating", m != null ? m.getRating() : null);
            result.add(row);
        }
        return ApiResponse.success(result);
    }

    // 获取平台统计概览
    @GetMapping("/square/stats")
    public ApiResponse<?> squareStats() {
        Map<String, Object> stats = new HashMap<>();
        stats.put("totalMovies", movieRepository.count());
        // 使用原生 SQL 快速计数（避免 JPA 全表扫描超时）
        try {
            stats.put("totalRatings", ratingRepository.countFast());
        } catch (Exception e) {
            stats.put("totalRatings", 0);
        }
        stats.put("totalUsers", userRepository.count());
        stats.put("totalComments", movieCommentRepository.count());
        // 评分最高的电影 TOP5
        try {
            List<Movie> topRated = movieRepository.findHotMovies(org.springframework.data.domain.PageRequest.of(0, 5)).getContent();
            topRated.sort((a, b) -> {
                double ra = a.getRating() != null ? a.getRating() : 0;
                double rb = b.getRating() != null ? b.getRating() : 0;
                return Double.compare(rb, ra);
            });
            stats.put("topRatedMovies", topRated.stream().limit(5).collect(Collectors.toList()));
        } catch (Exception e) {
            stats.put("topRatedMovies", java.util.Collections.emptyList());
        }
        return ApiResponse.success(stats);
    }

    // 获取话题专题推荐（冷门佳片、经典重温、高分动画等）
    @GetMapping("/square/topics")
    public ApiResponse<?> squareTopics() {
        List<Map<String, Object>> topics = new ArrayList<>();

        // 专题1：冷门佳片 — 评分高但评分人数少
        List<Movie> allMovies = movieRepository.findHotMovies(org.springframework.data.domain.PageRequest.of(0, 500)).getContent();
        List<Movie> hiddenGems = allMovies.stream()
                .filter(m -> m.getRating() != null && m.getRating() >= 3.5 && (m.getRatingCount() == null || m.getRatingCount() < 50))
                .limit(6)
                .collect(Collectors.toList());
        Map<String, Object> topic1 = new HashMap<>();
        topic1.put("key", "hidden-gems");
        topic1.put("title", "冷门佳片");
        topic1.put("description", "评分很高但关注度不高的宝藏电影");
        topic1.put("icon", "💎");
        topic1.put("movies", hiddenGems);
        topics.add(topic1);

        // 专题2：经典重温 — 2000年以前的老电影
        List<Movie> classics = allMovies.stream()
                .filter(m -> m.getReleaseDate() != null && m.getReleaseDate().compareTo("2000") < 0)
                .filter(m -> m.getRating() != null && m.getRating() >= 3.0)
                .limit(6)
                .collect(Collectors.toList());
        Map<String, Object> topic2 = new HashMap<>();
        topic2.put("key", "classics");
        topic2.put("title", "经典重温");
        topic2.put("description", "2000年以前的经典电影，值得回味");
        topic2.put("icon", "📽️");
        topic2.put("movies", classics);
        topics.add(topic2);

        // 专题3：高分动画
        List<Movie> animations = allMovies.stream()
                .filter(m -> m.getGenres() != null && m.getGenres().contains("Animation"))
                .filter(m -> m.getRating() != null && m.getRating() >= 3.5)
                .limit(6)
                .collect(Collectors.toList());
        Map<String, Object> topic3 = new HashMap<>();
        topic3.put("key", "top-animation");
        topic3.put("title", "高分动画");
        topic3.put("description", "评分最高的动画电影合集");
        topic3.put("icon", "🎨");
        topic3.put("movies", animations);
        topics.add(topic3);

        return ApiResponse.success(topics);
    }

    // ======== 电影评分 ========

    // 用户对电影评分（0.5-5.0，步进0.5）
    @PostMapping("/movies/{movieId}/rate")
    public ApiResponse<?> rateMovie(@RequestHeader("Authorization") String token,
                                    @PathVariable Long movieId,
                                    @RequestBody Map<String, Object> body) {
        Long userId = uid(token);
        Double ratingValue = ((Number) body.get("rating")).doubleValue();
        if (ratingValue < 0.5 || ratingValue > 5.0) {
            return ApiResponse.fail(400, "评分范围为0.5-5.0");
        }

        // 写入/更新 Rating 表
        Rating existing = ratingRepository.findByUserIdAndMovieId(userId, movieId);
        if (existing != null) {
            existing.setRating(ratingValue);
            existing.setTimestamp(System.currentTimeMillis() / 1000);
            ratingRepository.save(existing);
        } else {
            Rating r = new Rating();
            r.setUserId(userId);
            r.setMovieId(movieId);
            r.setRating(ratingValue);
            r.setTimestamp(System.currentTimeMillis() / 1000);
            ratingRepository.save(r);
        }

        // 同步写入 UserBehavior 表（供统计图表和推荐算法使用）
        List<UserBehavior> existingBehaviors = userBehaviorRepository.findByUserIdAndMovieId(userId, movieId);
        UserBehavior rateBehavior = existingBehaviors.stream()
                .filter(b -> "rate".equals(b.getBehaviorType()))
                .findFirst().orElse(null);
        if (rateBehavior != null) {
            rateBehavior.setRatingValue((int) Math.round(ratingValue));
            userBehaviorRepository.save(rateBehavior);
        } else {
            UserBehavior b = new UserBehavior();
            b.setUserId(userId);
            b.setMovieId(movieId);
            b.setBehaviorType("rate");
            b.setRatingValue((int) Math.round(ratingValue));
            userBehaviorRepository.save(b);
        }

        // 更新电影平均评分
        Double avg = ratingRepository.getAverageRating(movieId);
        Integer cnt = ratingRepository.getRatingCount(movieId);
        movieRepository.updateRatingStats(movieId, avg != null ? avg : 0.0, cnt != null ? cnt : 0);

        Map<String, Object> result = new HashMap<>();
        result.put("movieId", movieId);
        result.put("rating", ratingValue);
        result.put("avgRating", avg);
        result.put("ratingCount", cnt);
        return ApiResponse.success(result);
    }

    // 获取当前用户对某电影的评分
    @GetMapping("/movies/{movieId}/my-rating")
    public ApiResponse<?> getMyRating(@RequestHeader("Authorization") String token, @PathVariable Long movieId) {
        Long userId = uid(token);
        Rating r = ratingRepository.findByUserIdAndMovieId(userId, movieId);
        if (r != null) {
            Map<String, Object> data = new HashMap<>();
            data.put("rating", r.getRating());
            return ApiResponse.success(data);
        }
        return ApiResponse.success(null);
    }

    // ======== 群体推荐 ========

    // 基于影单成员融合兴趣生成群体推荐
    @GetMapping("/lists/{listId}/group-recommendations")
    public ApiResponse<?> groupRecommendations(@PathVariable Long listId,
                                                @RequestParam(defaultValue = "10") int topN) {
        MovieList list = movieListRepository.findById(listId).orElse(null);
        if (list == null) return ApiResponse.fail(404, "影单不存在");

        // 收集所有成员ID（包括创建者）
        Set<Long> memberIds = new HashSet<>();
        memberIds.add(list.getOwnerUserId());
        if (list.getMembers() != null && !list.getMembers().isEmpty()) {
            for (String m : list.getMembers().split(",")) {
                try { memberIds.add(Long.parseLong(m.trim())); } catch (NumberFormatException ignored) {}
            }
        }

        // 聚合所有成员的喜欢行为
        Map<String, Integer> genreWeights = new HashMap<>();
        for (Long uid : memberIds) {
            List<UserBehavior> likes = userBehaviorRepository.findByUserIdAndBehaviorType(uid, "like");
            Set<Long> likedIds = likes.stream().map(UserBehavior::getMovieId).collect(Collectors.toSet());
            for (Movie m : movieRepository.findByIdIn(new ArrayList<>(likedIds))) {
                if (m.getGenres() == null) continue;
                for (String g : m.getGenres().split("\\|")) {
                    if (g.trim().isEmpty()) continue;
                    genreWeights.put(g, genreWeights.getOrDefault(g, 0) + 1);
                }
            }
        }

        if (genreWeights.isEmpty()) {
            // 无行为数据时回退到热门推荐
            List<Movie> hot = movieRepository.findHotMovies(org.springframework.data.domain.PageRequest.of(0, topN)).getContent();
            return ApiResponse.success(hot);
        }

        // 获取影单中已有的电影ID，避免重复推荐
        List<MovieListItem> items = movieListItemRepository.findByListIdOrderBySortOrderAsc(listId);
        Set<Long> existingIds = items.stream().map(MovieListItem::getMovieId).collect(Collectors.toSet());

        // 按群体兴趣排序热门电影
        List<Movie> pool = movieRepository.findHotMovies(org.springframework.data.domain.PageRequest.of(0, 200)).getContent();
        pool.sort((a, b) -> Integer.compare(scoreGenre(b, genreWeights), scoreGenre(a, genreWeights)));
        List<Movie> result = pool.stream()
                .filter(m -> !existingIds.contains(m.getId()))
                .limit(topN)
                .collect(Collectors.toList());
        return ApiResponse.success(result);
    }

    private int scoreGenre(Movie m, Map<String, Integer> weights) {
        if (m.getGenres() == null) return 0;
        int s = 0;
        for (String g : m.getGenres().split("\\|")) s += weights.getOrDefault(g, 0);
        return s;
    }

    // ======== 用户搜索 ========

    @GetMapping("/users/search")
    public ApiResponse<?> searchUsers(@RequestParam String keyword) {
        List<User> users = userRepository.findByKeyword(keyword);
        List<Map<String, Object>> result = new ArrayList<>();
        for (User u : users) {
            Map<String, Object> item = new HashMap<>();
            item.put("id", u.getId());
            item.put("username", u.getUsername());
            item.put("avatar", u.getAvatar());
            result.add(item);
        }
        return ApiResponse.success(result);
    }

    // ======== 通知触发的增强版操作 ========

    // 邀请成员（带通知）
    @PostMapping("/lists/{listId}/members")
    public ApiResponse<?> addMember(@RequestHeader("Authorization") String token,
                                    @PathVariable Long listId,
                                    @RequestBody Map<String, Object> body) {
        Long userId = uid(token);
        MovieList list = movieListRepository.findById(listId).orElse(null);
        if (list == null) return ApiResponse.fail(404, "影单不存在");
        if (!list.getOwnerUserId().equals(userId)) {
            return ApiResponse.fail(403, "只有创建者可以邀请成员");
        }
        String username = (String) body.get("username");
        if (username == null || username.trim().isEmpty()) {
            return ApiResponse.fail(400, "请输入用户名");
        }
        User memberUser = userRepository.findByUsername(username.trim());
        if (memberUser == null) {
            return ApiResponse.fail(404, "用户 '" + username + "' 不存在");
        }
        Long memberUserId = memberUser.getId();
        String members = list.getMembers() == null ? "" : list.getMembers();
        Set<String> memberSet = new HashSet<>(Arrays.asList(members.split(",")));
        memberSet.add(String.valueOf(memberUserId));
        list.setMembers(String.join(",", memberSet));
        movieListRepository.save(list);

        // 发送通知给被邀请用户
        User owner = userRepository.findById(userId).orElse(null);
        String ownerName = owner != null ? owner.getUsername() : "有人";
        notificationService.createNotification(memberUserId, "invite",
                ownerName + " 邀请您加入影单《" + list.getName() + "》", listId);

        return ApiResponse.success("ok");
    }

    // 移除影单成员
    @DeleteMapping("/lists/{listId}/members/{memberUserId}")
    public ApiResponse<?> removeMember(@RequestHeader("Authorization") String token,
                                        @PathVariable Long listId,
                                        @PathVariable Long memberUserId) {
        Long userId = uid(token);
        MovieList list = movieListRepository.findById(listId).orElse(null);
        if (list == null) return ApiResponse.fail(404, "影单不存在");
        if (!list.getOwnerUserId().equals(userId)) {
            return ApiResponse.fail(403, "只有创建者可以移除成员");
        }
        String members = list.getMembers() == null ? "" : list.getMembers();
        Set<String> memberSet = new HashSet<>(Arrays.asList(members.split(",")));
        memberSet.remove(String.valueOf(memberUserId));
        list.setMembers(memberSet.isEmpty() ? null : String.join(",", memberSet));
        movieListRepository.save(list);
        return ApiResponse.success("ok");
    }

    // 添加影单评论（带通知）
    @PostMapping("/lists/{listId}/comments")
    public ApiResponse<?> addListComment(@RequestHeader("Authorization") String token,
                                         @PathVariable Long listId,
                                         @Validated @RequestBody MovieListCommentRequest req) {
        Long userId = uid(token);
        User user = userRepository.findById(userId).orElse(null);
        MovieListComment c = new MovieListComment();
        c.setListId(listId);
        c.setUserId(userId);
        c.setUsername(user == null ? "匿名用户" : user.getUsername());
        c.setContent(req.getContent());
        MovieListComment saved = movieListCommentRepository.save(c);

        // 通知影单创建者和其他成员
        MovieList list = movieListRepository.findById(listId).orElse(null);
        if (list != null) {
            String commenterName = user != null ? user.getUsername() : "匿名用户";
            String msg = commenterName + " 在影单《" + list.getName() + "》中发表了评论";
            if (!list.getOwnerUserId().equals(userId)) {
                notificationService.createNotification(list.getOwnerUserId(), "comment", msg, listId);
            }
            if (list.getMembers() != null && !list.getMembers().isEmpty()) {
                for (String m : list.getMembers().split(",")) {
                    try {
                        Long mid = Long.parseLong(m.trim());
                        if (!mid.equals(userId)) {
                            notificationService.createNotification(mid, "comment", msg, listId);
                        }
                    } catch (NumberFormatException ignored) {}
                }
            }
        }
        return ApiResponse.success(saved);
    }

    // ======== 广场投票/PK ========

    // 获取PK候选：随机两部高评分电影
    @GetMapping("/square/pk-candidates")
    public ApiResponse<?> pkCandidates() {
        List<Movie> pool = movieRepository.findHotMovies(PageRequest.of(0, 100)).getContent();
        if (pool.size() < 2) return ApiResponse.fail(500, "电影数量不足");
        Collections.shuffle(pool);
        Movie m1 = pool.get(0);
        Movie m2 = pool.get(1);
        Map<String, Object> data = new HashMap<>();
        data.put("movieA", m1);
        data.put("movieB", m2);
        return ApiResponse.success(data);
    }

    // 提交投票
    @PostMapping("/square/vote")
    public ApiResponse<?> squareVote(@RequestHeader("Authorization") String token,
                                     @RequestBody Map<String, Object> body) {
        Long userId = uid(token);
        Long winnerId = Long.valueOf(((Number) body.get("winnerId")).longValue());
        Long loserId = ((Number) body.get("loserId")).longValue();

        // 记录喜欢行为
        UserBehavior b = new UserBehavior();
        b.setUserId(userId);
        b.setMovieId(winnerId);
        b.setBehaviorType("square_vote");
        userBehaviorRepository.save(b);

        Map<String, Object> result = new HashMap<>();
        result.put("winnerId", winnerId);
        result.put("loserId", loserId);
        return ApiResponse.success(result);
    }

    // 获取投票统计
    @GetMapping("/square/vote-stats")
    public ApiResponse<?> voteStats() {
        // 按被投票次数排序，返回Top20
        List<Object[]> raw = userBehaviorRepository.countVotesGroupByMovie();
        List<Map<String, Object>> stats = new ArrayList<>();
        for (Object[] row : raw) {
            Long movieId = ((Number) row[0]).longValue();
            Long voteCount = ((Number) row[1]).longValue();
            Movie m = movieRepository.findById(movieId).orElse(null);
            if (m != null) {
                Map<String, Object> item = new HashMap<>();
                item.put("movie", m);
                item.put("voteCount", voteCount);
                stats.add(item);
            }
        }
        stats.sort((a, b) -> Long.compare(
                (Long) b.get("voteCount"), (Long) a.get("voteCount")));
        return ApiResponse.success(stats);
    }
}
