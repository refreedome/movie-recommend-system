package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.AlgorithmConfig;
import com.example.movierecommendation.admin.mapper.AlgorithmConfigMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AlgorithmConfigService {

    @Autowired
    private AlgorithmConfigMapper algorithmConfigMapper;

    public List<AlgorithmConfig> getAllConfigs() {
        return algorithmConfigMapper.findAll();
    }

    public AlgorithmConfig getConfigByName(String name) {
        return algorithmConfigMapper.findByName(name);
    }

    public List<AlgorithmConfig> getConfigsByType(String configType) {
        return algorithmConfigMapper.findByType(configType);
    }

    public List<AlgorithmConfig> getConfigsByUserGroup(String userGroup) {
        return algorithmConfigMapper.findByUserGroup(userGroup);
    }

    @Transactional
    public AlgorithmConfig createConfig(AlgorithmConfig config) {
        algorithmConfigMapper.insert(config);
        return config;
    }

    @Transactional
    public boolean updateConfig(AlgorithmConfig config) {
        return algorithmConfigMapper.update(config) > 0;
    }

    @Transactional
    public boolean deleteConfig(Long id) {
        return algorithmConfigMapper.delete(id) > 0;
    }

    public Double getAlphaValue(String userGroup) {
        if (userGroup != null && !userGroup.isEmpty() && !"default".equals(userGroup)) {
            AlgorithmConfig groupConfig = algorithmConfigMapper.findByNameAndUserGroup("alpha", userGroup);
            if (groupConfig != null) {
                return groupConfig.getValue();
            }
        }
        AlgorithmConfig defaultConfig = algorithmConfigMapper.findByName("alpha");
        return defaultConfig != null ? defaultConfig.getValue() : 0.5;
    }
}
