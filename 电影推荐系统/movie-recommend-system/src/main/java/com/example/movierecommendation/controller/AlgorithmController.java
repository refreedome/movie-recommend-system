package com.example.movierecommendation.controller;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.example.movierecommendation.model.AlgorithmConfig;
import com.example.movierecommendation.service.AlgorithmConfigService;
import java.util.List;

@RestController
@RequestMapping("/algorithm")
public class AlgorithmController {

    @Autowired
    private AlgorithmConfigService configService;

    // 配置管理
    @GetMapping("/config")
    public ResponseEntity<?> getDefaultConfig() {
        return ResponseEntity.ok(configService.getDefaultConfig());
    }

    @GetMapping("/configs")
    public ResponseEntity<?> getAllConfigs() {
        return ResponseEntity.ok(configService.getAllConfigs());
    }

    @GetMapping("/configs/type/{configType}")
    public ResponseEntity<?> getConfigsByType(@PathVariable String configType) {
        return ResponseEntity.ok(configService.getConfigsByType(configType));
    }

    @GetMapping("/configs/group/{userGroup}")
    public ResponseEntity<?> getConfigsByUserGroup(@PathVariable String userGroup) {
        return ResponseEntity.ok(configService.getConfigsByUserGroup(userGroup));
    }

    @PostMapping("/config")
    public ResponseEntity<?> createConfig(
            @RequestParam String configName,
            @RequestParam String configValue,
            @RequestParam String configType,
            @RequestParam(required = false) String userGroup,
            @RequestParam(required = false) String description) {
        AlgorithmConfig config = new AlgorithmConfig();
        config.setConfigName(configName);
        config.setConfigValue(configValue);
        config.setConfigType(configType);
        config.setUserGroup(userGroup);
        config.setDescription(description);
        return ResponseEntity.ok(configService.addConfig(config));
    }

    @PutMapping("/config/{id}")
    public ResponseEntity<?> updateConfig(
            @PathVariable Long id,
            @RequestParam String configName,
            @RequestParam String configValue,
            @RequestParam String configType,
            @RequestParam(required = false) String userGroup,
            @RequestParam(required = false) String description) {
        AlgorithmConfig config = new AlgorithmConfig();
        config.setConfigName(configName);
        config.setConfigValue(configValue);
        config.setConfigType(configType);
        config.setUserGroup(userGroup);
        config.setDescription(description);
        return ResponseEntity.ok(configService.updateConfig(id, config));
    }

    @DeleteMapping("/config/{id}")
    public ResponseEntity<?> deleteConfig(@PathVariable Long id) {
        configService.deleteConfig(id);
        return ResponseEntity.ok().body("Config deleted successfully");
    }

    @GetMapping("/alpha")
    public ResponseEntity<?> getAlphaWeight(@RequestParam(required = false) String userGroup) {
        return ResponseEntity.ok(configService.getAlphaWeight(userGroup));
    }

    // 算法评估
    @PostMapping("/evaluate/{algorithmType}")
    public ResponseEntity<?> evaluateAlgorithm(
            @PathVariable String algorithmType,
            @RequestParam(defaultValue = "all") String timePeriod) {
        // 这里可以实现算法评估逻辑
        return ResponseEntity.ok().body("Algorithm evaluation result");
    }

    @PostMapping("/evaluate/all")
    public ResponseEntity<?> evaluateAllAlgorithms(
            @RequestParam(defaultValue = "all") String timePeriod) {
        // 这里可以实现所有算法的评估逻辑
        return ResponseEntity.ok().body("All algorithms evaluation result");
    }

    @GetMapping("/evaluation/recent")
    public ResponseEntity<?> getRecentEvaluations(
            @RequestParam(defaultValue = "10") int limit) {
        // 这里可以实现获取最近评估记录的逻辑
        return ResponseEntity.ok().body("Recent evaluation records");
    }

    @GetMapping("/evaluation/comparison")
    public ResponseEntity<?> getAlgorithmComparison() {
        // 这里可以实现算法对比数据的逻辑
        return ResponseEntity.ok().body("Algorithm comparison data");
    }

    @GetMapping("/evaluation/trend")
    public ResponseEntity<?> getEvaluationTrend(
            @RequestParam String startTime,
            @RequestParam String endTime) {
        // 这里可以实现评估趋势分析的逻辑
        return ResponseEntity.ok().body("Evaluation trend analysis");
    }
}