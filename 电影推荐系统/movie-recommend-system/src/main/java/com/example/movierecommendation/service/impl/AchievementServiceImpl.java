package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.service.AchievementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import javax.annotation.PostConstruct;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AchievementServiceImpl implements AchievementService {

    @Autowired private AchievementRepository achievementRepository;
    @Autowired private UserAchievementRepository userAchievementRepository;
    @Autowired private UserBehaviorRepository userBehaviorRepository;
    @Autowired private com.example.movierecommendation.repository.RatingRepository ratingRepository;
    @Autowired private MovieCommentRepository movieCommentRepository;
    @Autowired private MovieListRepository movieListRepository;
    @Autowired private MovieRepository movieRepository;
    @Autowired private WatchlistItemRepository watchlistItemRepository;
    @Autowired private UserRepository userRepository;
    @Autowired private UserFollowRepository userFollowRepository;

    private static final List<Object[]> ACHIEVEMENT_DEFS = List.of(
        new Object[]{"初次评分", "完成第一次电影评分", "⭐", "rating_count", 1},
        new Object[]{"影评达人", "评分达到10部电影", "🌟", "rating_count", 10},
        new Object[]{"百星评委", "评分达到100部电影", "💯", "rating_count", 100},
        new Object[]{"初识电影", "发表第一条评论", "💬", "comment_count", 1},
        new Object[]{"妙语连珠", "发表10条评论", "📝", "comment_count", 10},
        new Object[]{"意见领袖", "发表50条评论", "🎤", "comment_count", 50},
        new Object[]{"清单收集者", "创建第一个影单", "📋", "list_count", 1},
        new Object[]{"影单管理者", "创建5个影单", "📂", "list_count", 5},
        new Object[]{"类型探索者", "评价过5种不同类型的电影", "🎨", "genre_count", 5},
        new Object[]{"类型收藏家", "评价过10种不同类型的电影", "🏆", "genre_count", 10},
        new Object[]{"全能影迷", "评价过15种不同类型的电影", "🌈", "genre_count", 15},
        new Object[]{"社交新星", "首次关注他人", "🤝", "follow_count", 1},
        new Object[]{"人气之星", "获得10个粉丝", "👑", "follower_count", 10},
        new Object[]{"电影极客", "评分达到50部电影", "🎬", "rating_count", 50},
        new Object[]{"终极影迷", "评分达到200部电影", "🎪", "rating_count", 200},
        new Object[]{"待看清單", "想看列表达到10部", "📌", "watchlist_count", 10},
        new Object[]{"评论之星", "评论获得50个赞", "👍", "comment_likes", 50},
        new Object[]{"资深玩家", "解锁10个成就", "🔓", "achievement_count", 10}
    );

    @PostConstruct
    @Override
    public void initAchievements() {
        if (achievementRepository.count() == 0) {
            for (Object[] def : ACHIEVEMENT_DEFS) {
                Achievement a = new Achievement();
                a.setName((String) def[0]);
                a.setDescription((String) def[1]);
                a.setIcon((String) def[2]);
                a.setConditionType((String) def[3]);
                a.setConditionValue((Integer) def[4]);
                achievementRepository.save(a);
            }
        }
    }

    @Override
    public void checkAndUnlock(Long userId) {
        initAchievements(); // ensure initialized
        List<Achievement> all = achievementRepository.findAll();
        for (Achievement a : all) {
            if (userAchievementRepository.existsByUserIdAndAchievementId(userId, a.getId())) continue;
            int current = getCurrentValue(userId, a.getConditionType());
            if (current >= a.getConditionValue()) {
                UserAchievement ua = new UserAchievement();
                ua.setUserId(userId);
                ua.setAchievementId(a.getId());
                userAchievementRepository.save(ua);
            }
        }
    }

    private int getCurrentValue(Long userId, String type) {
        try {
            switch (type) {
                case "rating_count": {
                    var ratings = ratingRepository.findByUserId(userId);
                    return ratings != null ? ratings.size() : 0;
                }
                case "comment_count": {
                    var comments = movieCommentRepository.findByUserId(userId);
                    return comments != null ? comments.size() : 0;
                }
                case "list_count": {
                    var lists = movieListRepository.findByOwnerUserId(userId);
                    return lists != null ? lists.size() : 0;
                }
                case "genre_count": {
                    var ratings = ratingRepository.findByUserId(userId);
                    Set<String> genres = new HashSet<>();
                    if (ratings != null) {
                        for (var r : ratings) {
                            Movie m = movieRepository.findById(r.getMovieId()).orElse(null);
                            if (m != null && m.getGenres() != null)
                                genres.addAll(List.of(m.getGenres().split("\\|")));
                        }
                    }
                    return genres.size();
                }
                case "follow_count": return (int) userFollowRepository.countByFollowerId(userId);
                case "follower_count": return (int) userFollowRepository.countByFolloweeId(userId);
                case "watchlist_count": return (int) watchlistItemRepository.countByUserId(userId);
                case "comment_likes": {
                    var comments = movieCommentRepository.findByUserId(userId);
                    if (comments == null) return 0;
                    return comments.stream().mapToInt(c -> c.getLikes() != null ? c.getLikes() : 0).sum();
                }
                case "achievement_count": return (int) userAchievementRepository.countByUserId(userId);
            }
        } catch (Exception e) { System.err.println("[Achievement] error for " + type + ": " + e.getMessage()); }
        return 0;
    }

    @Override
    public List<Map<String, Object>> getUserAchievements(Long userId) {
        List<UserAchievement> unlocked = userAchievementRepository.findByUserId(userId);
        Set<Long> unlockedIds = unlocked.stream().map(UserAchievement::getAchievementId).collect(Collectors.toSet());
        List<Achievement> all = achievementRepository.findAll();
        List<Map<String, Object>> result = new ArrayList<>();
        for (Achievement a : all) {
            Map<String, Object> m = new HashMap<>();
            m.put("id", a.getId());
            m.put("name", a.getName());
            m.put("description", a.getDescription());
            m.put("icon", a.getIcon());
            m.put("unlocked", unlockedIds.contains(a.getId()));
            m.put("conditionType", a.getConditionType());
            m.put("conditionValue", a.getConditionValue());
            m.put("currentValue", getCurrentValue(userId, a.getConditionType()));
            unlocked.stream().filter(ua -> ua.getAchievementId().equals(a.getId()))
                    .findFirst().ifPresent(ua -> m.put("unlockedAt", ua.getUnlockedAt()));
            result.add(m);
        }
        return result;
    }

    @Override
    public List<Map<String, Object>> getAllAchievements(Long userId) {
        return getUserAchievements(userId);
    }

    @Override
    public List<Achievement> findAll() {
        return achievementRepository.findAll();
    }
}
