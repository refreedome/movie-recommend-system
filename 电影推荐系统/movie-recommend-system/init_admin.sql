-- 创建admin表（如果不存在）
CREATE TABLE IF NOT EXISTS `admin` (
  `id` bigint NOT NULL AUTO_INCREMENT,
  `username` varchar(50) NOT NULL,
  `password` varchar(100) NOT NULL,
  `avatar` varchar(255) DEFAULT NULL COMMENT '头像URL',
  `create_time` datetime DEFAULT CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_username` (`username`)
) ENGINE=InnoDB AUTO_INCREMENT=2 DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

-- 插入默认管理员账号
-- 用户名: admin
-- 密码: admin123
INSERT INTO `admin` (`username`, `password`, `avatar`) 
VALUES ('admin', 'admin123', NULL)
ON DUPLICATE KEY UPDATE `password` = 'admin123';

-- 如果需要添加更多管理员，可以取消下面的注释
-- INSERT INTO `admin` (`username`, `password`, `avatar`) VALUES ('superadmin', 'super123', NULL);
