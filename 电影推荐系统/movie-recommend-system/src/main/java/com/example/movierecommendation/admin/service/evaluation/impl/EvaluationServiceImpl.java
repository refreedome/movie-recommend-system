package com.example.movierecommendation.admin.service.evaluation.impl;

import com.example.movierecommendation.admin.entity.EvaluationMetrics;
import com.example.movierecommendation.admin.entity.Movie;
import com.example.movierecommendation.admin.entity.Rating;
import com.example.movierecommendation.admin.mapper.EvaluationMetricsMapper;
import com.example.movierecommendation.admin.mapper.MovieMapper;
import com.example.movierecommendation.admin.mapper.RatingMapper;
import com.example.movierecommendation.admin.service.ContentBasedService;
import com.example.movierecommendation.admin.service.HybridRecommendationService;
import com.example.movierecommendation.admin.service.UserBasedCFService;
import com.example.movierecommendation.admin.service.evaluation.EvaluationService;
import com.example.movierecommendation.admin.service.evaluation.metrics.*;
import com.example.movierecommendation.admin.service.evaluation.model.EvaluationResult;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.*;
import java.util.concurrent.*;
import java.util.stream.Collectors;

@Service
public class EvaluationServiceImpl implements EvaluationService {

    @Autowired
    private UserBasedCFService cfService;

    @Autowired
    private ContentBasedService cbService;

    @Autowired
    private HybridRecommendationService hybridService;

    @Autowired
    private RatingMapper ratingMapper;

    @Autowired
    private MovieMapper movieMapper;

    @Autowired
    private EvaluationMetricsMapper evaluationMapper;

    @Autowired
    private PrecisionCalculator precisionCalculator;

    @Autowired
    private RecallCalculator recallCalculator;

    @Autowired
    private CoverageCalculator coverageCalculator;

    @Autowired
    private NoveltyCalculator noveltyCalculator;

    private static final int TOP_N = 10;
    private static final int MAX_TEST_USERS = 15;
    private static final double RELEVANT_THRESHOLD = 4.0;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public EvaluationMetrics evaluateAlgorithm(String algorithmType, String timePeriod) {
        System.out.println("========== 开始评估算法 ==========");
        System.out.println("算法类型: " + algorithmType);
        System.out.println("时间段: " + timePeriod);
        System.out.println("=====================================");

        LocalDateTime startTime = LocalDateTime.now();

        List<Long> testUsers = getTestUsersForTraditionalEval();

        if (testUsers.isEmpty()) {
            System.err.println("错误: 没有找到测试用户");
            throw new RuntimeException("没有找到测试用户，请检查数据库中是否有评分数据");
        }

        System.out.println("✓ 测试用户数量: " + testUsers.size());

        Map<Long, Double> globalMovieAvgRatings = preloadAllMovieAvgRatings();
        List<Movie> allMovies = movieMapper.findAll();
        System.out.println("✓ 预加载电影平均分完成，共 " + globalMovieAvgRatings.size() + " 部电影");

        EvaluationResult result = new EvaluationResult();

        for (Long userId : testUsers) {
            try {
                System.out.println("\n正在评估用户 " + userId + " (" + (result.getProcessedUsers() + 1) + "/" + testUsers.size() + ")");

                List<Rating> allUserRatings = ratingMapper.findByUserId(userId);

                if (allUserRatings.size() < 5) {
                    System.out.println("  用户 " + userId + " 评分数不足(<5)，跳过");
                    continue;
                }

                List<Rating> trainRatings = new ArrayList<>();
                List<Rating> testRatings = new ArrayList<>();
                splitTrainTest(allUserRatings, trainRatings, testRatings);

                System.out.println("  训练集: " + trainRatings.size() + " 条, 测试集: " + testRatings.size() + " 条");

                if (trainRatings.isEmpty() || testRatings.isEmpty()) {
                    System.out.println("  训练集或测试集为空，跳过");
                    continue;
                }

                List<Movie> recommendations = getRecommendationsFromTrainSet(userId, algorithmType, trainRatings);

                if (recommendations == null || recommendations.isEmpty()) {
                    System.out.println("  ⚠️ 用户 " + userId + " 没有推荐结果，跳过");
                    continue;
                }

                Set<Long> testRelevantMovies = getTestRelevantMovies(testRatings);

                if (testRelevantMovies.isEmpty()) {
                    System.out.println("  ⚠️ 测试集中没有高分电影（≥" + RELEVANT_THRESHOLD + "），该用户计入但指标为0");
                    result.setProcessedUsers(result.getProcessedUsers() + 1);
                    continue;
                }

                Set<Long> recommendedMovieIds = recommendations.stream()
                    .map(Movie::getMovieId)
                    .collect(Collectors.toSet());

                result.getAllRecommendedMovies().addAll(recommendedMovieIds);

                long hitCount = recommendedMovieIds.stream()
                    .filter(testRelevantMovies::contains)
                    .count();

                double userPrecision = recommendations.size() > 0 ?
                    (double) hitCount / recommendations.size() : 0.0;

                double userRecall = testRelevantMovies.size() > 0 ?
                    (double) hitCount / testRelevantMovies.size() : 0.0;

                double userNovelty = noveltyCalculator.calculateNoveltyWithExclusion(
                    recommendations, trainRatings);

                result.setTotalRecommendations(result.getTotalRecommendations() + recommendations.size());
                result.setRelevantRecommendations(result.getRelevantRecommendations() + (int) hitCount);
                result.setPrecision(result.getPrecision() + userPrecision);
                result.setRecall(result.getRecall() + userRecall);
                result.setNovelty(result.getNovelty() + userNovelty);
                result.setProcessedUsers(result.getProcessedUsers() + 1);

                System.out.println("  ✓ 推荐" + recommendations.size() + "部");
                System.out.println("    - 命中测试集高分电影: " + hitCount + " 部");
                System.out.println("    - 测试集相关物品总数: " + testRelevantMovies.size());
                System.out.println("    - 准确率: " + String.format("%.2f", userPrecision * 100) + "%");
                System.out.println("    - 召回率: " + String.format("%.2f", userRecall * 100) + "%");
                System.out.println("    - 新颖性: " + String.format("%.2f", userNovelty));

            } catch (Exception e) {
                System.err.println("评估用户 " + userId + " 时出错: " + e.getMessage());
                e.printStackTrace();
            }
        }

        if (result.getProcessedUsers() == 0) {
            throw new RuntimeException("没有成功评估任何用户");
        }

        double avgPrecision = result.getPrecision() / result.getProcessedUsers() * 100;
        double avgRecall = result.getRecall() / result.getProcessedUsers() * 100;
        double coverage = coverageCalculator.calculateCoverage(
            result.getAllRecommendedMovies(), movieMapper.count());
        double avgNovelty = result.getNovelty() / result.getProcessedUsers();

        LocalDateTime endTime = LocalDateTime.now();

        EvaluationMetrics metrics = new EvaluationMetrics();
        metrics.setAlgorithmType(algorithmType);
        metrics.setEvalStartTime(startTime);
        metrics.setEvalEndTime(endTime);
        metrics.setTestUserCount(result.getProcessedUsers());
        metrics.setPrecision(round2(clampPercent(avgPrecision)));
        metrics.setRecall(round2(clampPercent(avgRecall)));
        metrics.setCoverage(round2(clampPercent(coverage)));
        metrics.setNovelty(Math.round(avgNovelty * 10000.0) / 10000.0);
        metrics.setTotalRecommendations(result.getTotalRecommendations());
        metrics.setRelevantRecommendations(result.getRelevantRecommendations());
        metrics.setUniqueMoviesRecommended(result.getAllRecommendedMovies().size());
        metrics.setTotalMoviesInCatalog(movieMapper.count());
        metrics.setTimePeriod(timePeriod);

        evaluationMapper.insert(metrics);

        System.out.println("\n========== 评估完成 ==========");
        System.out.println("算法类型: " + algorithmType);
        System.out.println("测试用户数: " + result.getProcessedUsers());
        System.out.println("总推荐数: " + result.getTotalRecommendations());
        System.out.println("总命中数: " + result.getRelevantRecommendations());
        System.out.println("不同推荐电影数: " + result.getAllRecommendedMovies().size());
        System.out.println("电影库总数: " + movieMapper.count());
        System.out.println("-----------------------------------");
        System.out.println("准确率: " + metrics.getPrecision() + "%");
        System.out.println("召回率: " + metrics.getRecall() + "%");
        System.out.println("覆盖率: " + metrics.getCoverage() + "%");
        System.out.println("新颖性: " + metrics.getNovelty());
        System.out.println("耗时: " + java.time.Duration.between(startTime, endTime).getSeconds() + " 秒");
        System.out.println("=====================================\n");

        return metrics;
    }

    private void splitTrainTest(List<Rating> allRatings, List<Rating> trainRatings, List<Rating> testRatings) {
        allRatings.sort((r1, r2) -> {
            if (r1.getTimestamp() == null && r2.getTimestamp() == null) return 0;
            if (r1.getTimestamp() == null) return 1;
            if (r2.getTimestamp() == null) return -1;
            return r1.getTimestamp().compareTo(r2.getTimestamp());
        });

        int splitIndex = (int) (allRatings.size() * 0.8);

        for (int i = 0; i < allRatings.size(); i++) {
            if (i < splitIndex) {
                trainRatings.add(allRatings.get(i));
            } else {
                testRatings.add(allRatings.get(i));
            }
        }
        
        System.out.println("    [时间切分] 训练集: " + trainRatings.size() + " 条, 测试集: " + testRatings.size() + " 条");
    }

    private Set<Long> getTestRelevantMovies(List<Rating> testRatings) {
        return testRatings.stream()
            .filter(rating -> rating.getRating() != null && rating.getRating() >= RELEVANT_THRESHOLD)
            .map(Rating::getMovieId)
            .collect(Collectors.toSet());
    }

    private List<Movie> getRecommendationsFromTrainSet(Long userId, String algorithmType, List<Rating> trainRatings) {
        try {
            switch (algorithmType) {
                case "collaborative_filtering":
                    return getCFRecommendationsFromTrain(userId, trainRatings);

                case "content_based":
                    return getCBRecommendationsFromTrain(userId, trainRatings);

                case "hybrid":
                    return getHybridRecommendationsFromTrain(userId, trainRatings);

                default:
                    return Collections.emptyList();
            }
        } catch (Exception e) {
            System.err.println("获取推荐失败 (用户: " + userId + ", 算法: " + algorithmType + "): " + e.getMessage());
            return Collections.emptyList();
        }
    }

    private List<Movie> getCFRecommendationsFromTrain(Long userId, List<Rating> trainRatings) {
        Map<Long, Double> cfScores = cfService.recommendWithRatings(userId, TOP_N, trainRatings);
        if (cfScores == null || cfScores.isEmpty()) {
            return Collections.emptyList();
        }
        return cfScores.entrySet().stream()
            .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
            .limit(TOP_N)
            .map(entry -> {
                Movie movie = movieMapper.findById(entry.getKey());
                if (movie != null) {
                    movie.setAverageRating(entry.getValue());
                }
                return movie;
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    private List<Movie> getCBRecommendationsFromTrain(Long userId, List<Rating> trainRatings) {
        Map<Long, Double> cbScores = cbService.recommendWithRatings(userId, TOP_N, trainRatings);
        if (cbScores == null || cbScores.isEmpty()) {
            return Collections.emptyList();
        }
        return cbScores.entrySet().stream()
            .sorted(Map.Entry.<Long, Double>comparingByValue().reversed())
            .limit(TOP_N)
            .map(entry -> {
                Movie movie = movieMapper.findById(entry.getKey());
                if (movie != null) {
                    movie.setAverageRating(entry.getValue());
                }
                return movie;
            })
            .filter(Objects::nonNull)
            .collect(Collectors.toList());
    }

    private List<Movie> getHybridRecommendationsFromTrain(Long userId, List<Rating> trainRatings) {
        return hybridService.getHybridRecommendationsWithRatings(userId, TOP_N, "default", trainRatings);
    }

    @Override
    public Map<String, Object> evaluateAllAlgorithms(String timePeriod) {
        Map<String, Object> results = new HashMap<>();

        String[] algorithms = {"collaborative_filtering", "content_based", "hybrid"};
        List<EvaluationMetrics> allMetrics = Collections.synchronizedList(new ArrayList<>());

        System.out.println("\n========== 开始并行评估所有算法 ==========");
        System.out.println("使用线程池并行执行，预计提速2-3倍");

        ExecutorService executor = Executors.newFixedThreadPool(3);
        List<Future<?>> futures = new ArrayList<>();

        for (String algo : algorithms) {
            final String algorithmType = algo;
            futures.add(executor.submit(() -> {
                try {
                    System.out.println("\n【线程-" + Thread.currentThread().getName() + "】开始评估: " + algorithmType);
                    long algoStartTime = System.currentTimeMillis();
                    EvaluationMetrics metrics = evaluateAlgorithm(algorithmType, timePeriod);
                    long algoEndTime = System.currentTimeMillis();
                    System.out.println("【线程-" + Thread.currentThread().getName() + "】完成评估: " + algorithmType +
                                     ", 耗时: " + (algoEndTime - algoStartTime) / 1000.0 + " 秒");
                    allMetrics.add(metrics);
                } catch (Exception e) {
                    System.err.println("【线程-" + Thread.currentThread().getName() + "】评估算法 " + algorithmType + " 失败: " + e.getMessage());
                    e.printStackTrace();
                }
            }));
        }

        for (Future<?> future : futures) {
            try {
                future.get();
            } catch (Exception e) {
                System.err.println("等待任务完成时出错: " + e.getMessage());
                e.printStackTrace();
            }
        }

        executor.shutdown();

        System.out.println("\n========== 所有算法评估完成 ==========");

        results.put("metrics", allMetrics);
        results.put("comparison", evaluationMapper.getAlgorithmComparison());
        results.put("timestamp", LocalDateTime.now());

        return results;
    }

    @Override
    public List<Map<String, Object>> getTrendAnalysis(String startTime, String endTime) {
        List<Map<String, Object>> rows = evaluationMapper.getTrendAnalysis(startTime, endTime);
        for (Map<String, Object> row : rows) {
            clampAvgPercentFields(row);
        }
        return rows;
    }

    @Override
    public List<EvaluationMetrics> getRecentEvaluations(int limit) {
        List<EvaluationMetrics> list = evaluationMapper.findRecent(limit);
        for (EvaluationMetrics m : list) {
            normalizePercentMetrics(m);
        }
        return list;
    }

    @Override
    public List<Map<String, Object>> getAlgorithmComparison() {
        List<Map<String, Object>> rows = evaluationMapper.getAlgorithmComparison();
        for (Map<String, Object> row : rows) {
            clampAvgPercentFields(row);
        }
        return rows;
    }

    private Map<Long, Double> preloadAllMovieAvgRatings() {
        Map<Long, Double> avgRatings = new HashMap<>();
        List<Movie> allMovies = movieMapper.findAll();

        for (Movie movie : allMovies) {
            Double avgRating = movieMapper.getMovieAverageRating(movie.getMovieId());
            if (avgRating != null) {
                avgRatings.put(movie.getMovieId(), avgRating);
            }
        }

        return avgRatings;
    }

    private List<Long> getTestUsersForTraditionalEval() {
        System.out.println("========== 获取测试用户列表 ==========");

        List<Long> activeUsers = ratingMapper.findActiveUsers(MAX_TEST_USERS * 5);
        System.out.println("从数据库查询到活跃用户数: " + activeUsers.size());

        if (activeUsers.isEmpty()) {
            activeUsers = ratingMapper.findAllUsersWithRatings(MAX_TEST_USERS * 10);
            System.out.println("放宽条件后查询到用户数: " + activeUsers.size());
        }

        if (activeUsers.isEmpty()) {
            throw new RuntimeException("数据库中没有任何评分数据，无法进行评估");
        }

        List<Long> qualifiedUsers = new ArrayList<>();

        for (Long userId : activeUsers) {
            try {
                List<Rating> userRatings = ratingMapper.findByUserId(userId);

                if (userRatings.size() >= 15) {
                    qualifiedUsers.add(userId);
                }

                if (qualifiedUsers.size() >= MAX_TEST_USERS) {
                    break;
                }
            } catch (Exception e) {
                System.err.println("  检查用户 " + userId + " 时出错: " + e.getMessage());
            }
        }

        System.out.println("找到 " + qualifiedUsers.size() + " 个符合条件的测试用户");

        return qualifiedUsers;
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static double clampPercent(double v) {
        if (Double.isNaN(v) || Double.isInfinite(v)) {
            return 0.0;
        }
        return Math.min(100.0, Math.max(0.0, v));
    }

    private void normalizePercentMetrics(EvaluationMetrics m) {
        if (m == null) {
            return;
        }
        m.setPrecision(round2(clampPercent(safeDouble(m.getPrecision()))));
        m.setRecall(round2(clampPercent(safeDouble(m.getRecall()))));
        m.setCoverage(round2(clampPercent(safeDouble(m.getCoverage()))));
    }

    private static double safeDouble(Double v) {
        return v == null ? 0.0 : v;
    }

    private void clampAvgPercentFields(Map<String, Object> row) {
        if (row == null) {
            return;
        }
        putClampedAvg(row, "avg_precision");
        putClampedAvg(row, "avg_recall");
        putClampedAvg(row, "avg_coverage");
    }

    private void putClampedAvg(Map<String, Object> row, String key) {
        Object o = row.get(key);
        if (!(o instanceof Number)) {
            return;
        }
        double v = ((Number) o).doubleValue();
        row.put(key, round2(clampPercent(v)));
    }
}
