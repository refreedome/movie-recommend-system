package com.example.movierecommendation.admin.service.evaluation;

import com.example.movierecommendation.admin.entity.EvaluationMetrics;
import java.util.List;
import java.util.Map;

public interface EvaluationService {

    EvaluationMetrics evaluateAlgorithm(String algorithmType, String timePeriod);

    Map<String, Object> evaluateAllAlgorithms(String timePeriod);

    List<Map<String, Object>> getTrendAnalysis(String startTime, String endTime);

    List<EvaluationMetrics> getRecentEvaluations(int limit);

    List<Map<String, Object>> getAlgorithmComparison();
}
