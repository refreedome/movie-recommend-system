-- 注意：表由 JPA Hibernate 自动创建（ddl-auto=update），此文件仅插入初始数据

-- 插入默认配置（忽略重复）
INSERT IGNORE INTO algorithm_configs (config_name, config_value, config_type, description) VALUES
('alpha_weight', '0.5', 'recommendation', '混合推荐算法的alpha权重'),
('cf_weight', '0.6', 'recommendation', '协同过滤权重'),
('cb_weight', '0.4', 'recommendation', '基于内容推荐权重'),
('default', 'default', 'system', '默认配置');

-- 插入测试数据（忽略重复）
INSERT IGNORE INTO users (username, password, email, user_group) VALUES
('admin', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17hWy', 'admin@example.com', 'admin'),
('user1', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17hWy', 'user1@example.com', 'user'),
('user2', '$2a$10$N9qo8uLOickgx2ZMRZoMyeIjZAgcfl7p92ldGxad68LJZdL17hWy', 'user2@example.com', 'user');

-- 中文电影数据已移除（无海报），电影数据通过 DataImportUtil 从 CSV 导入，均有海报

-- 演示评分数据（movie_id 对应 CSV 导入的电影ID）
INSERT IGNORE INTO ratings (user_id, movie_id, rating) VALUES
(2, 1, 5),
(2, 2, 4),
(2, 3, 5),
(3, 1, 5),
(3, 4, 4),
(3, 5, 5);

-- 插入演示评论数据（movie_id 对应 CSV 导入的电影ID）
INSERT IGNORE INTO movie_comment (movie_id, user_id, username, content, likes, created_at) VALUES
(1, 2, 'user1', 'Great movie, truly a classic!', 42, NOW()),
(1, 3, 'user2', 'One of the best films ever made.', 38, DATE_SUB(NOW(), INTERVAL 2 DAY)),
(2, 3, 'user2', 'Amazing storytelling and cinematography.', 25, DATE_SUB(NOW(), INTERVAL 5 DAY));
