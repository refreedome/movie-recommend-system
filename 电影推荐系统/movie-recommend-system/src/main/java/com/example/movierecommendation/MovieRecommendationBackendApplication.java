package com.example.movierecommendation;

import com.example.movierecommendation.util.DataImportUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
public class MovieRecommendationBackendApplication implements CommandLineRunner {

    @Autowired
    private DataImportUtil dataImportUtil;

    public static void main(String[] args) {
        SpringApplication.run(MovieRecommendationBackendApplication.class, args);
    }

    @Override
    public void run(String... args) throws Exception {
        // 只在数据库为空时自动导入数据
        new Thread(() -> {
            try {
                long movieCount = dataImportUtil.getMovieCount();
                if (movieCount == 0) {
                    System.out.println("数据库为空，开始导入数据...");
                    dataImportUtil.importAllData();
                    System.out.println("数据导入完成！");
                } else {
                    System.out.println("数据库已有 " + movieCount + " 部电影，跳过导入");
                }
            } catch (Exception e) {
                System.err.println("数据导入过程中发生错误: " + e.getMessage());
                e.printStackTrace();
            }
        }).start();
        System.out.println("后端服务启动完成，运行在 http://localhost:8081");
    }
}