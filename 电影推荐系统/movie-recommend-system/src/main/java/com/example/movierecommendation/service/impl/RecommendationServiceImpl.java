package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.model.Movie;
import com.example.movierecommendation.model.Rating;
import com.example.movierecommendation.model.UserBehavior;
import com.example.movierecommendation.model.UserInterestTag;
import com.example.movierecommendation.repository.MovieRepository;
import com.example.movierecommendation.repository.RatingRepository;
import com.example.movierecommendation.repository.UserBehaviorRepository;
import com.example.movierecommendation.repository.UserPreferenceRepository;
import com.example.movierecommendation.model.UserPreference;
import com.example.movierecommendation.dto.RecommendationDTO;
import com.example.movierecommendation.service.RecommendationService;
import com.example.movierecommendation.service.UserPreferenceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.HashMap;
import java.util.Set;
import java.util.HashSet;
import java.util.Random;
import java.util.stream.Collectors;

@Service
public class RecommendationServiceImpl implements RecommendationService {

    @Autowired
    private MovieRepository movieRepository;

    @Autowired
    private RatingRepository ratingRepository;
    @Autowired
    private UserBehaviorRepository userBehaviorRepository;

    @Autowired
    private UserPreferenceRepository userPreferenceRepository;

    @Autowired
    private UserPreferenceService userPreferenceService;

    @Override
    public List<Movie> getHybridRecommendations(Long userId, int topN, String userGroup, long seed) {
        Set<Long> disliked = userBehaviorRepository.findDislikedMovieIdsByUserId(userId).stream().collect(Collectors.toSet());

        // 获取比 topN 更多的候选，以便 shuffle 后有足够选择
        int fetchSize = seed > 0 ? Math.max(topN * 3, 60) : topN;
        List<Movie> cfRecommendations = getCollaborativeFilteringRecommendations(userId, fetchSize);
        List<Movie> cbRecommendations = getContentBasedRecommendations(userId, fetchSize);

        Map<Long, Movie> movieMap = new HashMap<>();
        Map<Long, Double> scores = new HashMap<>();

        UserPreference pref = userPreferenceRepository.findByUserId(userId).orElse(null);
        double cfWeight = pref != null ? pref.getCfWeight() : 0.5;
        double cbWeight = pref != null ? pref.getContentWeight() : 0.5;

        for (int i = 0; i < cfRecommendations.size(); i++) {
            Movie movie = cfRecommendations.get(i);
            if (movie == null || disliked.contains(movie.getId())) continue;
            movieMap.put(movie.getId(), movie);
            scores.put(movie.getId(), (fetchSize - i) * cfWeight);
        }

        for (int i = 0; i < cbRecommendations.size(); i++) {
            Movie movie = cbRecommendations.get(i);
            if (movie == null || disliked.contains(movie.getId())) continue;
            movieMap.put(movie.getId(), movie);
            double score = scores.getOrDefault(movie.getId(), 0.0);
            scores.put(movie.getId(), score + (fetchSize - i) * cbWeight);
        }

        List<Map.Entry<Long, Double>> sortedScores = new ArrayList<>(scores.entrySet());
        sortedScores.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        List<Movie> recommendations = new ArrayList<>();
        for (int i = 0; i < Math.min(fetchSize, sortedScores.size()); i++) {
            Long movieId = sortedScores.get(i).getKey();
            recommendations.add(movieMap.get(movieId));
        }

        // 当 seed > 0 时，用种子随机打乱结果，使"换一批"能返回不同推荐
        if (seed > 0 && recommendations.size() > topN) {
            Collections.shuffle(recommendations, new Random(seed));
            recommendations = recommendations.subList(0, Math.min(topN, recommendations.size()));
        } else if (recommendations.size() > topN) {
            recommendations = recommendations.subList(0, topN);
        }

        if (recommendations.isEmpty()) {
            return getHotMovies(topN);
        }

        return recommendations;
    }

    @Override
    public List<Movie> getCollaborativeFilteringRecommendations(Long userId, int topN) {
        List<Rating> userRatings = ratingRepository.findByUserId(userId);
        if (userRatings == null || userRatings.isEmpty()) {
            return getHotMovies(topN);
        }
        
        // 基于用户的协同过滤：找到与当前用户评分相似的用户，推荐他们高分但当前用户未看过的电影
        Set<Long> ratedMovieIds = userRatings.stream().map(Rating::getMovieId).collect(Collectors.toSet());
        Map<Long, Double> myRatings = new HashMap<>();
        for (Rating r : userRatings) {
            myRatings.put(r.getMovieId(), r.getRating());
        }

        // Step 1: 找出与当前用户有共同评分的用户（邻居）
        // 限制搜索范围：只从当前用户评分过的电影出发找邻居
        Map<Long, Map<Long, Double>> neighborRatings = new HashMap<>(); // userId -> {movieId -> rating}
        int neighborLimit = 50; // 最多50个邻居
        int found = 0;
        for (Rating myRating : userRatings) {
            if (found >= neighborLimit) break;
            List<Rating> sameMovieRatings = ratingRepository.findByMovieId(myRating.getMovieId());
            for (Rating smr : sameMovieRatings) {
                if (smr.getUserId().equals(userId)) continue;
                if (!neighborRatings.containsKey(smr.getUserId())) {
                    neighborRatings.put(smr.getUserId(), new HashMap<>());
                    found++;
                    if (found >= neighborLimit) break;
                }
            }
        }

        if (neighborRatings.isEmpty()) {
            return getHotMovies(topN);
        }

        // Step 2: 加载邻居用户的评分数据
        for (Long neighborId : neighborRatings.keySet()) {
            List<Rating> nRatings = ratingRepository.findByUserId(neighborId);
            Map<Long, Double> nMap = neighborRatings.get(neighborId);
            for (Rating r : nRatings) {
                nMap.put(r.getMovieId(), r.getRating());
            }
        }

        // Step 3: 计算与每个邻居的 Pearson 相关系数
        Map<Long, Double> neighborSimilarity = new HashMap<>();
        for (Map.Entry<Long, Map<Long, Double>> entry : neighborRatings.entrySet()) {
            Long neighborId = entry.getKey();
            Map<Long, Double> nMap = entry.getValue();
            // 找共同评分电影
            double sumXY = 0, sumX2 = 0, sumY2 = 0;
            double myAvg = myRatings.values().stream().mapToDouble(d -> d).average().orElse(3.0);
            double nAvg = nMap.values().stream().mapToDouble(d -> d).average().orElse(3.0);
            for (Long movieId : myRatings.keySet()) {
                if (nMap.containsKey(movieId)) {
                    double x = myRatings.get(movieId) - myAvg;
                    double y = nMap.get(movieId) - nAvg;
                    sumXY += x * y;
                    sumX2 += x * x;
                    sumY2 += y * y;
                }
            }
            double denom = Math.sqrt(sumX2) * Math.sqrt(sumY2);
            double sim = denom > 0 ? sumXY / denom : 0;
            if (sim > 0) {
                neighborSimilarity.put(neighborId, sim);
            }
        }

        if (neighborSimilarity.isEmpty()) {
            return getHotMovies(topN);
        }

        // Step 4: 预测当前用户对未评分电影的评分
        Map<Long, Double> predictedScores = new HashMap<>();
        for (Map.Entry<Long, Double> simEntry : neighborSimilarity.entrySet()) {
            Long neighborId = simEntry.getKey();
            double sim = simEntry.getValue();
            Map<Long, Double> nMap = neighborRatings.get(neighborId);
            for (Map.Entry<Long, Double> ratingEntry : nMap.entrySet()) {
                Long movieId = ratingEntry.getKey();
                if (ratedMovieIds.contains(movieId)) continue; // 已看过的跳过
                double weighted = sim * ratingEntry.getValue();
                predictedScores.merge(movieId, weighted, Double::sum);
            }
        }

        if (predictedScores.isEmpty()) {
            return getHotMovies(topN);
        }

        // Step 5: 按加权评分排序，取Top-N
        List<Map.Entry<Long, Double>> sortedScores = new ArrayList<>(predictedScores.entrySet());
        sortedScores.sort((a, b) -> b.getValue().compareTo(a.getValue()));

        List<Movie> recommendations = new ArrayList<>();
        for (int i = 0; i < Math.min(topN, sortedScores.size()); i++) {
            Long movieId = sortedScores.get(i).getKey();
            Movie movie = movieRepository.findById(movieId).orElse(null);
            if (movie != null) {
                recommendations.add(movie);
            }
        }

        if (recommendations.isEmpty()) {
            return getHotMovies(topN);
        }

        return recommendations;
    }

    /**
     * 基于用户兴趣画像（UserInterestTag）的内容推荐。
     * 动态计算兴趣标签权重，按类型匹配度对热门电影池排序，实现个性化推荐。
     */
    @Override
    public List<Movie> getContentBasedRecommendations(Long userId, int topN) {
        // 1. 动态计算用户兴趣标签权重（综合评分+喜欢+浏览+评论）
        List<UserInterestTag> tags = userPreferenceService.computeDynamicTagWeights(userId);

        // 2. 构建 genre → weight 映射（Double 0~1）
        Map<String, Double> genreWeights = new HashMap<>();
        if (tags != null) {
            for (UserInterestTag tag : tags) {
                if (tag.getTagName() != null && !tag.getTagName().isEmpty() && tag.getWeight() != null) {
                    genreWeights.put(tag.getTagName(), tag.getWeight());
                }
            }
        }

        // 3. 补充：用户显式"喜欢"的电影类型作为额外加权
        Set<Long> likedIds = new HashSet<>();
        List<UserBehavior> likes = userBehaviorRepository.findByUserIdAndBehaviorType(userId, "like");
        if (likes != null && !likes.isEmpty()) {
            likedIds = likes.stream().map(UserBehavior::getMovieId).collect(Collectors.toSet());
            List<Movie> likedMovies = movieRepository.findByIdIn(new ArrayList<>(likedIds));
            for (Movie m : likedMovies) {
                if (m.getGenres() == null) continue;
                for (String g : m.getGenres().split("\\|")) {
                    String genre = g.trim();
                    if (genre.isEmpty()) continue;
                    // 在标签权重基础上叠加喜欢加权（每部喜欢+0.15，最高1.0）
                    genreWeights.merge(genre, 0.15, (old, add) -> Math.min(old + add, 1.0));
                }
            }
        }

        if (genreWeights.isEmpty()) {
            return getHotMovies(topN);
        }

        // 4. 从热门电影池中按类型匹配度排序
        List<Movie> pool;
        try {
            pool = movieRepository.findHotMovies(PageRequest.of(0, 300)).getContent();
        } catch (Exception e) {
            return getHotMovies(topN);
        }

        final Map<String, Double> finalWeights = genreWeights;
        final Set<Long> finalLikedIds = likedIds;

        // 计算每部电影与用户兴趣画像的匹配度
        List<Movie> candidates = new ArrayList<>(pool);
        candidates.sort((a, b) -> Double.compare(
                scoreByInterestTags(b, finalWeights),
                scoreByInterestTags(a, finalWeights)
        ));

        // 5. 过滤已喜欢的，返回 TopN
        return candidates.stream()
                .filter(m -> !finalLikedIds.contains(m.getId()))
                .limit(topN)
                .collect(Collectors.toList());
    }

    /**
     * 根据兴趣标签权重计算电影匹配分数
     */
    private double scoreByInterestTags(Movie movie, Map<String, Double> genreWeights) {
        if (movie.getGenres() == null) return 0;
        double score = 0;
        for (String g : movie.getGenres().split("\\|")) {
            String genre = g.trim();
            if (genre.isEmpty()) continue;
            score += genreWeights.getOrDefault(genre, 0.0);
        }
        return score;
    }

    /**
     * 获取用户兴趣标签中最高的几个类型名（用于推荐理由）
     */
    private List<String> getTopInterestGenres(Long userId, int limit) {
        List<UserInterestTag> tags = userPreferenceService.computeDynamicTagWeights(userId);
        if (tags == null || tags.isEmpty()) return Collections.emptyList();
        return tags.stream()
                .filter(t -> t.getTagName() != null && t.getWeight() != null && t.getWeight() > 0.1)
                .sorted((a, b) -> Double.compare(b.getWeight(), a.getWeight()))
                .limit(limit)
                .map(UserInterestTag::getTagName)
                .collect(Collectors.toList());
    }

    @Override
    public List<Movie> getHotMovies(int topN) {
        try {
            Page<Movie> page = movieRepository.findHotMovies(PageRequest.of(0, topN));
            List<Movie> result = page.getContent();
            if (result.isEmpty()) {
                return movieRepository.findAll(PageRequest.of(0, topN)).getContent();
            }
            return result;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }

    @Override
    public List<RecommendationDTO> getHybridRecommendationsWithReason(Long userId, int topN, String userGroup, long seed) {
        List<Movie> movies = getHybridRecommendations(userId, topN, userGroup, seed);
        List<RecommendationDTO> recommendations = new ArrayList<>();

        for (Movie movie : movies) {
            String[] reasonAndSource = generateRecommendationReasonWithSource(userId, movie);
            double score = calculateScore(userId, movie);
            recommendations.add(new RecommendationDTO(movie, reasonAndSource[0], reasonAndSource[1], score));
        }

        return recommendations;
    }

    /**
     * 返回 [reason, reasonSource] 数组
     * reasonSource: cf | cb-genre | cb-director | cb-actor | high-rating | hot-trend | preference
     */
    private String[] generateRecommendationReasonWithSource(Long userId, Movie movie) {
        String[] genreTemplates = {"%s类型的大作，正合您的口味 😎", "看来您对%s电影情有独钟 🎯",
            "为您精选了一部%s佳作 👀", "%s爱好者必看！为您找到这部宝藏 🎬",
            "根据您对%s的偏好，发现这部高分好片 ✨"};
        String[] directorTemplates = {"%s导演的风格独树一帜，这部同样精彩 🎥",
            "您喜欢的导演%s又有好作品了 📽️", "%s导演的代表作级别，不容错过 🏆"};
        String[] actorTemplates = {"%s的演技在这部片里炸裂 💥", "有%s出演，质量有保证 ⭐",
            "发现了一部%s倾情出演的好片 🎭"};
        String[] highRatingTemplates = {"这部%s评分超高，社区影迷一致推荐 🔥",
            "%s高分神作，错过可惜 🏅", "这部%s被誉为经典中的经典 💎",
            "看过的都说好！%s口碑爆棚 📢"};
        String[] cfTemplates = {"和您口味相似的小伙伴们都在看这部 🫂",
            "豆瓣网友热荐：这部电影超对您胃口 🤝", "志同道合的影迷向您推荐这部作品 💬"};
        String[] hotTemplates = {"近期社区热议的话题之作 📈", "最近大家都在刷的这部，您看了吗？🔥",
            "本周热门电影榜单上的实力选手 🏃"};
        String[] fallbackTemplates = {"我们觉得您会喜欢这部 😊", "量身定制的推荐，请查收 📬",
            "发现一部可能合您口味的隐藏好片 🕵️", "AI小影为您精心挑选 🎁",
            "根据您的观影DNA匹配到了这部 🧬"};

        java.util.Random rand = new java.util.Random();

        // 1. 优先使用兴趣画像标签 → 匹配电影类型
        List<String> topGenres = getTopInterestGenres(userId, 5);
        if (movie.getGenres() != null && !topGenres.isEmpty()) {
            for (String g : movie.getGenres().split("\\|")) {
                String genre = g.trim();
                if (genre.isEmpty()) continue;
                if (topGenres.contains(genre)) {
                    String tpl = genreTemplates[rand.nextInt(genreTemplates.length)];
                    return new String[]{String.format(tpl, genre), "cb-genre"};
                }
            }
        }

        // 2. 基于"喜欢"行为匹配导演/演员
        List<UserBehavior> likes = userBehaviorRepository.findByUserIdAndBehaviorType(userId, "like");
        if (likes != null && !likes.isEmpty()) {
            Set<Long> likedIds = likes.stream().map(UserBehavior::getMovieId).collect(Collectors.toSet());
            List<Movie> likedMovies = movieRepository.findByIdIn(new ArrayList<>(likedIds));
            Map<String, Integer> directorWeights = new HashMap<>();
            Map<String, Integer> actorWeights = new HashMap<>();
            for (Movie m : likedMovies) {
                if (m.getDirector() != null && !m.getDirector().isEmpty())
                    directorWeights.put(m.getDirector(), directorWeights.getOrDefault(m.getDirector(), 0) + 1);
                if (m.getActors() != null)
                    for (String a : m.getActors().split(","))
                        if (!a.trim().isEmpty())
                            actorWeights.put(a.trim(), actorWeights.getOrDefault(a.trim(), 0) + 1);
            }
            if (movie.getDirector() != null && !movie.getDirector().isEmpty()
                    && directorWeights.containsKey(movie.getDirector())) {
                String tpl = directorTemplates[rand.nextInt(directorTemplates.length)];
                return new String[]{String.format(tpl, movie.getDirector()), "cb-director"};
            }
            if (movie.getActors() != null) {
                for (String a : movie.getActors().split(",")) {
                    String actor = a.trim();
                    if (!actor.isEmpty() && actorWeights.containsKey(actor)) {
                        String tpl = actorTemplates[rand.nextInt(actorTemplates.length)];
                        return new String[]{String.format(tpl, actor), "cb-actor"};
                    }
                }
            }
        }

        // 3. 协同过滤
        List<Rating> userRatings = ratingRepository.findByUserId(userId);
        if (userRatings != null && !userRatings.isEmpty() && movie.getRatingCount() != null && movie.getRatingCount() > 100) {
            return new String[]{cfTemplates[rand.nextInt(cfTemplates.length)], "cf"};
        }

        // 4. 高评分
        if (movie.getRating() != null && movie.getRating() >= 4.0) {
            String genrePart = "";
            if (movie.getGenres() != null && !movie.getGenres().isEmpty()) {
                genrePart = movie.getGenres().split("\\|")[0].trim();
            }
            String tpl = highRatingTemplates[rand.nextInt(highRatingTemplates.length)];
            return new String[]{String.format(tpl, genrePart.isEmpty() ? "" : genrePart + " "), "high-rating"};
        }

        // 5. 热门趋势
        if (movie.getRatingCount() != null && movie.getRatingCount() > 500) {
            return new String[]{hotTemplates[rand.nextInt(hotTemplates.length)], "hot-trend"};
        }

        return new String[]{fallbackTemplates[rand.nextInt(fallbackTemplates.length)], "preference"};
    }

    @Override
    public String generateRecommendationReason(Long userId, Movie movie) {
        return generateRecommendationReasonWithSource(userId, movie)[0];
    }

    private double calculateScore(Long userId, Movie movie) {
        double score = 0.0;
        
        // 基于评分
        if (movie.getRating() != null) {
            score += movie.getRating() * 0.3;
        }
        
        // 基于评分人数
        if (movie.getRatingCount() != null) {
            score += Math.min(movie.getRatingCount() / 100000.0, 5.0) * 0.2;
        }
        
        // 基于兴趣标签类型匹配
        List<UserInterestTag> tags = userPreferenceService.computeDynamicTagWeights(userId);
        if (tags != null && !tags.isEmpty() && movie.getGenres() != null) {
            Map<String, Double> tagWeights = new HashMap<>();
            for (UserInterestTag t : tags) {
                if (t.getTagName() != null && t.getWeight() != null) {
                    tagWeights.put(t.getTagName(), t.getWeight());
                }
            }
            for (String g : movie.getGenres().split("\\|")) {
                String genre = g.trim();
                if (genre.isEmpty()) continue;
                score += tagWeights.getOrDefault(genre, 0.0) * 0.5;
            }
        }
        
        return score;
    }
}
