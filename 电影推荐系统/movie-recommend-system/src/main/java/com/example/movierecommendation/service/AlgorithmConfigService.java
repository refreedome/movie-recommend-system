package com.example.movierecommendation.service;

import com.example.movierecommendation.model.AlgorithmConfig;
import java.util.List;

public interface AlgorithmConfigService {
    List<AlgorithmConfig> getAllConfigs();
    AlgorithmConfig getDefaultConfig();
    List<AlgorithmConfig> getConfigsByType(String configType);
    List<AlgorithmConfig> getConfigsByUserGroup(String userGroup);
    AlgorithmConfig addConfig(AlgorithmConfig config);
    AlgorithmConfig updateConfig(Long id, AlgorithmConfig config);
    void deleteConfig(Long id);
    Double getAlphaWeight(String userGroup);
}