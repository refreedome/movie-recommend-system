package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.AlgorithmConfig;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AlgorithmConfigRepository extends JpaRepository<AlgorithmConfig, Long> {
    List<AlgorithmConfig> findByConfigType(String configType);
    List<AlgorithmConfig> findByUserGroup(String userGroup);
    AlgorithmConfig findByConfigName(String configName);
}