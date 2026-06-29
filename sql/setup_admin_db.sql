-- 管理系统建表脚本
USE movie_recommend;

-- 电影表
CREATE TABLE IF NOT EXISTS movie (
    movieId INT NOT NULL AUTO_INCREMENT,
    title VARCHAR(500) NOT NULL,
    genres VARCHAR(500) DEFAULT NULL,
    average_rating DOUBLE DEFAULT NULL,
    rating_count INT DEFAULT 0,
    release_year INT DEFAULT NULL,
    poster VARCHAR(1000) DEFAULT NULL,
    director VARCHAR(200) DEFAULT NULL,
    actors VARCHAR(1000) DEFAULT NULL,
    PRIMARY KEY (movieId),
    KEY idx_title (title(100))
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 用户表
CREATE TABLE IF NOT EXISTS user (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL,
    password VARCHAR(200) NOT NULL,
    email VARCHAR(200) DEFAULT NULL,
    avatar_url VARCHAR(500) DEFAULT NULL,
    age INT DEFAULT NULL,
    gender VARCHAR(10) DEFAULT NULL,
    preferred_genres VARCHAR(500) DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    last_login_time DATETIME DEFAULT NULL,
    user_group VARCHAR(50) DEFAULT 'default',
    is_active TINYINT(1) DEFAULT 1,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 评分表
CREATE TABLE IF NOT EXISTS rating (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    movie_id BIGINT NOT NULL,
    rating DOUBLE NOT NULL,
    timestamp DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_movie (user_id, movie_id),
    KEY idx_user_id (user_id),
    KEY idx_movie_id (movie_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 管理员表
CREATE TABLE IF NOT EXISTS admin (
    id BIGINT NOT NULL AUTO_INCREMENT,
    username VARCHAR(100) NOT NULL,
    password VARCHAR(200) NOT NULL,
    avatar VARCHAR(500) DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 算法配置表
CREATE TABLE IF NOT EXISTS algorithm_config (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(200) NOT NULL,
    value DOUBLE DEFAULT 0.5,
    description VARCHAR(500) DEFAULT NULL,
    config_type VARCHAR(50) DEFAULT NULL,
    target_user_group VARCHAR(100) DEFAULT 'default',
    created_at DATETIME DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_name_group (name, target_user_group)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 评估指标表
CREATE TABLE IF NOT EXISTS evaluation_metrics (
    id BIGINT NOT NULL AUTO_INCREMENT,
    algorithm_type VARCHAR(50) NOT NULL,
    eval_start_time DATETIME DEFAULT NULL,
    eval_end_time DATETIME DEFAULT NULL,
    test_user_count INT DEFAULT 0,
    `precision` DOUBLE DEFAULT 0,
    `recall` DOUBLE DEFAULT 0,
    coverage DOUBLE DEFAULT 0,
    novelty DOUBLE DEFAULT 0,
    total_recommendations INT DEFAULT 0,
    relevant_recommendations INT DEFAULT 0,
    unique_movies_recommended INT DEFAULT 0,
    total_movies_in_catalog INT DEFAULT 0,
    time_period VARCHAR(50) DEFAULT 'all',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_algorithm (algorithm_type),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 评论表
CREATE TABLE IF NOT EXISTS comment (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    movie_id INT NOT NULL,
    content TEXT NOT NULL,
    create_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    update_time DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_movie (user_id, movie_id),
    KEY idx_user_id (user_id),
    KEY idx_movie_id (movie_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 收藏表
CREATE TABLE IF NOT EXISTS favorite (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    movie_id INT NOT NULL,
    favorite_name VARCHAR(200) DEFAULT '默认收藏',
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_movie (user_id, movie_id),
    KEY idx_user_id (user_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 推荐记录表
CREATE TABLE IF NOT EXISTS recommend_log (
    id BIGINT NOT NULL AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    movie_id INT NOT NULL,
    score DOUBLE DEFAULT 0,
    algorithm VARCHAR(50) DEFAULT NULL,
    create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_user_id (user_id),
    KEY idx_create_time (create_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 插入默认管理员
INSERT IGNORE INTO admin (username, password, avatar) VALUES ('admin', 'admin123', NULL);

-- 插入默认算法配置
INSERT IGNORE INTO algorithm_config (name, value, description, config_type, target_user_group) 
VALUES ('alpha', 0.5, '混合推荐中协同过滤权重(0~1)', 'weight', 'default');

-- 从用户系统复制电影数据
INSERT IGNORE INTO movie (movieId, title, genres, average_rating, rating_count, release_year)
SELECT 
    m.id AS movieId,
    m.title,
    m.genres,
    m.rating AS average_rating,
    m.rating_count,
    CAST(SUBSTRING(m.release_date, 1, 4) AS UNSIGNED) AS release_year
FROM movie_recommendation.movies m
WHERE m.title IS NOT NULL;

-- 从用户系统复制评分数据（rating字段为INT，需要转为DOUBLE）
INSERT IGNORE INTO rating (user_id, movie_id, rating, timestamp)
SELECT 
    r.user_id,
    r.movie_id,
    CAST(r.rating AS DOUBLE) / 2.0,
    FROM_UNIXTIME(r.timestamp) AS timestamp
FROM movie_recommendation.ratings r
LIMIT 100000;

-- 从用户系统复制用户数据到管理用户表
INSERT IGNORE INTO user (id, username, password, email, create_time)
SELECT 
    u.id,
    u.username,
    u.password,
    u.email,
    u.created_at
FROM movie_recommendation.users u
LIMIT 1000;

-- 更新电影平均评分
UPDATE movie m 
SET m.average_rating = (
    SELECT AVG(r.rating) FROM rating r WHERE r.movie_id = m.movieId
),
m.rating_count = (
    SELECT COUNT(*) FROM rating r WHERE r.movie_id = m.movieId
);
