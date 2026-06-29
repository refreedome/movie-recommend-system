package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.AlgorithmConfig;
import com.example.movierecommendation.admin.entity.EvaluationMetrics;
import com.example.movierecommendation.admin.service.AlgorithmConfigService;
import com.example.movierecommendation.admin.service.evaluation.EvaluationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/algorithm")
public class AdminAlgorithmController {

    @Autowired
    private AlgorithmConfigService algorithmConfigService;

    @Autowired
    private EvaluationService evaluationService;

    @GetMapping("/config")
    public AlgorithmConfig getConfig() {
        return algorithmConfigService.getConfigByName("alpha");
    }

    @GetMapping("/configs")
    public List<AlgorithmConfig> getAllConfigs() {
        return algorithmConfigService.getAllConfigs();
    }

    @GetMapping("/configs/type/{configType}")
    public List<AlgorithmConfig> getConfigsByType(@PathVariable String configType) {
        return algorithmConfigService.getConfigsByType(configType);
    }

    @GetMapping("/configs/group/{userGroup}")
    public List<AlgorithmConfig> getConfigsByUserGroup(@PathVariable String userGroup) {
        return algorithmConfigService.getConfigsByUserGroup(userGroup);
    }

    @PostMapping("/config")
    public Map<String, Object> createConfig(@RequestBody AlgorithmConfig config) {
        Map<String, Object> result = new HashMap<>();
        try {
            AlgorithmConfig created = algorithmConfigService.createConfig(config);
            result.put("code", 200);
            result.put("data", created);
            result.put("message", "配置创建成功");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "配置创建失败: " + e.getMessage());
        }
        return result;
    }

    @PutMapping("/config/{id}")
    public Map<String, Object> updateConfig(@PathVariable Long id, @RequestBody AlgorithmConfig config) {
        Map<String, Object> result = new HashMap<>();
        try {
            config.setId(id);
            boolean updated = algorithmConfigService.updateConfig(config);
            if (updated) {
                result.put("code", 200);
                result.put("message", "配置更新成功");
            } else {
                result.put("code", 500);
                result.put("message", "配置更新失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "配置更新失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/config/{id}")
    public Map<String, Object> deleteConfig(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            boolean deleted = algorithmConfigService.deleteConfig(id);
            if (deleted) {
                result.put("code", 200);
                result.put("message", "配置删除成功");
            } else {
                result.put("code", 500);
                result.put("message", "配置删除失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "配置删除失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/alpha")
    public Map<String, Object> getAlphaValue(@RequestParam(required = false) String userGroup) {
        Map<String, Object> result = new HashMap<>();
        Double alpha = algorithmConfigService.getAlphaValue(userGroup);
        result.put("code", 200);
        result.put("data", alpha);
        result.put("userGroup", userGroup != null ? userGroup : "default");
        return result;
    }

    @PostMapping("/evaluate/{algorithmType}")
    public Map<String, Object> evaluateAlgorithm(
            @PathVariable String algorithmType,
            @RequestParam(defaultValue = "all") String timePeriod) {
        Map<String, Object> result = new HashMap<>();
        try {
            EvaluationMetrics metrics = evaluationService.evaluateAlgorithm(algorithmType, timePeriod);
            result.put("code", 200);
            result.put("data", metrics);
            result.put("message", "评估完成");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "评估失败: " + e.getMessage());
        }
        return result;
    }

    @PostMapping("/evaluate/all")
    public Map<String, Object> evaluateAllAlgorithms(
            @RequestParam(defaultValue = "all") String timePeriod) {
        Map<String, Object> result = new HashMap<>();
        try {
            Map<String, Object> evaluationResults = evaluationService.evaluateAllAlgorithms(timePeriod);
            result.put("code", 200);
            result.put("data", evaluationResults);
            result.put("message", "所有算法评估完成");
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "评估失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/evaluation/recent")
    public Map<String, Object> getRecentEvaluations(
            @RequestParam(defaultValue = "10") int limit) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<EvaluationMetrics> evaluations = evaluationService.getRecentEvaluations(limit);
            result.put("code", 200);
            result.put("data", evaluations);
            result.put("count", evaluations.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取评估记录失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/evaluation/comparison")
    public Map<String, Object> getAlgorithmComparison() {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> comparison = evaluationService.getAlgorithmComparison();
            result.put("code", 200);
            result.put("data", comparison);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取对比数据失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/evaluation/trend")
    public Map<String, Object> getTrendAnalysis(
            @RequestParam String startTime,
            @RequestParam String endTime) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> trend = evaluationService.getTrendAnalysis(startTime, endTime);
            result.put("code", 200);
            result.put("data", trend);
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取趋势数据失败: " + e.getMessage());
        }
        return result;
    }
}
