package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.model.AlgorithmConfig;
import com.example.movierecommendation.repository.AlgorithmConfigRepository;
import com.example.movierecommendation.service.AlgorithmConfigService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class AlgorithmConfigServiceImpl implements AlgorithmConfigService {

    @Autowired
    private AlgorithmConfigRepository configRepository;

    @Override
    public List<AlgorithmConfig> getAllConfigs() {
        return configRepository.findAll();
    }

    @Override
    public AlgorithmConfig getDefaultConfig() {
        return configRepository.findByConfigName("default");
    }

    @Override
    public List<AlgorithmConfig> getConfigsByType(String configType) {
        return configRepository.findByConfigType(configType);
    }

    @Override
    public List<AlgorithmConfig> getConfigsByUserGroup(String userGroup) {
        return configRepository.findByUserGroup(userGroup);
    }

    @Override
    public AlgorithmConfig addConfig(AlgorithmConfig config) {
        return configRepository.save(config);
    }

    @Override
    public AlgorithmConfig updateConfig(Long id, AlgorithmConfig config) {
        AlgorithmConfig existingConfig = configRepository.findById(id).orElse(null);
        if (existingConfig != null) {
            existingConfig.setConfigName(config.getConfigName());
            existingConfig.setConfigValue(config.getConfigValue());
            existingConfig.setConfigType(config.getConfigType());
            existingConfig.setUserGroup(config.getUserGroup());
            existingConfig.setDescription(config.getDescription());
            return configRepository.save(existingConfig);
        }
        return null;
    }

    @Override
    public void deleteConfig(Long id) {
        configRepository.deleteById(id);
    }

    @Override
    public Double getAlphaWeight(String userGroup) {
        // 获取用户组的alpha权重，默认为0.5
        AlgorithmConfig config = configRepository.findByConfigName("alpha_weight" + (userGroup != null ? "_" + userGroup : ""));
        if (config != null) {
            return Double.parseDouble(config.getConfigValue());
        }
        return 0.5;
    }
}