-- 创建评论表
CREATE TABLE IF NOT EXISTS `comment` (
  `id` BIGINT NOT NULL AUTO_INCREMENT COMMENT '主键ID',
  `user_id` BIGINT NOT NULL COMMENT '用户ID',
  `movie_id` INT NOT NULL COMMENT '电影ID',
  `content` TEXT NOT NULL COMMENT '评论内容',
  `create_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '创建时间',
  `update_time` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP COMMENT '更新时间',
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_user_movie` (`user_id`, `movie_id`) COMMENT '一个用户在一个电影下只保留一条评论',
  KEY `idx_user_id` (`user_id`) COMMENT '用户ID索引',
  KEY `idx_movie_id` (`movie_id`) COMMENT '电影ID索引',
  KEY `idx_create_time` (`create_time`) COMMENT '创建时间索引',
  CONSTRAINT `fk_comment_user` FOREIGN KEY (`user_id`) REFERENCES `user` (`id`) ON DELETE CASCADE,
  CONSTRAINT `fk_comment_movie` FOREIGN KEY (`movie_id`) REFERENCES `movie` (`movieId`) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='用户评论表';

-- 插入一些测试数据（可选）
-- INSERT INTO `comment` (`user_id`, `movie_id`, `content`) VALUES 
-- (1, 1, '这是一部非常经典的电影，剧情紧凑，演员表演出色！'),
-- (1, 2, '科幻特效很棒，但故事情节略显薄弱。'),
-- (2, 1, '同意楼上的观点，确实是一部好电影。'),
-- (2, 3, '动作场面很精彩，值得一看！');
