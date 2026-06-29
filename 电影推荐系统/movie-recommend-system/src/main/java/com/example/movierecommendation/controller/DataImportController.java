package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.util.DataImportUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.io.IOException;

@RestController
@RequestMapping("/api/data")
public class DataImportController {

    @Autowired
    private DataImportUtil dataImportUtil;

    @PostMapping("/import")
    public String importData() {
        try {
            dataImportUtil.importAllData();
            return "Data imported successfully";
        } catch (IOException e) {
            e.printStackTrace();
            return "Import failed: " + e.getMessage();
        }
    }

    @PostMapping("/update-posters")
    public ApiResponse<?> updatePosters() {
        try {
            String result = dataImportUtil.updatePostersFromOmdb();
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.fail(500, "OMDB poster update failed: " + e.getMessage());
        }
    }

    @PostMapping("/update-tmdb-posters")
    public ApiResponse<?> updateTmdbPosters() {
        try {
            String result = dataImportUtil.updatePostersFromTmdb();
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.fail(500, "TMDB poster update failed: " + e.getMessage());
        }
    }

    @PostMapping("/update-chinese-posters")
    public ApiResponse<?> updateChinesePosters() {
        try {
            String result = dataImportUtil.updateChineseMoviePosters();
            return ApiResponse.success(result);
        } catch (Exception e) {
            return ApiResponse.fail(500, "Chinese poster update failed: " + e.getMessage());
        }
    }
}
