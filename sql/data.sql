-- 创建用户表
CREATE TABLE IF NOT EXISTS users (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(255) NOT NULL,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL,
    phone VARCHAR(20),
    avatar VARCHAR(255),
    user_group VARCHAR(50),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 创建电影表
CREATE TABLE IF NOT EXISTS movies (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    title VARCHAR(255) NOT NULL,
    original_title VARCHAR(255),
    rating DOUBLE,
    rating_count INT,
    release_date VARCHAR(50),
    runtime INT,
    genres VARCHAR(255),
    director VARCHAR(255),
    writers VARCHAR(255),
    actors VARCHAR(255),
    description TEXT,
    poster VARCHAR(255),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

-- 创建评分表
CREATE TABLE IF NOT EXISTS ratings (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    movie_id BIGINT NOT NULL,
    rating DOUBLE NOT NULL,
    timestamp BIGINT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- 创建算法配置表
CREATE TABLE IF NOT EXISTS algorithm_configs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    config_name VARCHAR(255) NOT NULL,
    config_value VARCHAR(255) NOT NULL,
    config_type VARCHAR(50),
    user_group VARCHAR(50),
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
);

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

INSERT IGNORE INTO movies (title, original_title, rating, rating_count, release_date, genres, director, description) VALUES
('肖申克的救赎', 'The Shawshank Redemption', 4.85, 2563421, '1994-09-23', 'Drama|Crime', '弗兰克·德拉邦特', '20世纪40年代末，银行家安迪·杜佛兰被错误地判处终身监禁，罪名是谋杀了他的妻子和她的情人。在肖申克监狱中，安迪逐渐与瑞德成为朋友，瑞德是一个能够为狱友们搞到各种违禁品的囚犯。安迪利用自己的金融知识为监狱官员洗钱，同时也在暗中策划着自己的越狱计划。经过20年的努力，安迪终于成功逃脱，并揭露了监狱长的腐败行为。'),
('霸王别姬', 'Farewell My Concubine', 4.80, 1892345, '1993-01-01', 'Drama|Romance', '陈凯歌', '段小楼与程蝶衣是一对师兄弟，两人合演的《霸王别姬》誉满京城，程蝶衣对段小楼的感情超越了兄弟之情。段小楼娶妓女菊仙为妻，程蝶衣自此饮恨。文革中，段小楼为求自保，揭发程蝶衣的同性恋身份，程蝶衣万念俱灰，在演出中自刎。'),
('阿甘正传', 'Forrest Gump', 4.75, 2345678, '1994-06-23', 'Drama|Romance', '罗伯特·泽米吉斯', '阿甘是一个智商只有75的低能儿，但他心地善良、纯真正直。他先后成为大学橄榄球明星、越战英雄、乒乓球外交使者、亿万富翁，经历了美国近代史的重要事件。他始终爱着 childhood friend珍妮，最终与她走到了一起。'),
('泰坦尼克号', 'Titanic', 4.70, 2134567, '1997-11-01', 'Drama|Romance', '詹姆斯·卡梅隆', '1912年，泰坦尼克号首次航行，穷画家杰克与富家女罗丝在船上相遇并相爱。沉船事故发生后，杰克将生存的机会让给了罗丝，自己冻死在冰冷的海水中。'),
('这个杀手不太冷', 'Léon', 4.70, 1987654, '1994-09-14', 'Drama|Action', '吕克·贝松', '纽约黑帮杀手莱昂无意间搭救了一个全家被杀害的小女孩玛蒂尔达。玛蒂尔达为了替家人报仇，请求莱昂教她杀人技术。在相处过程中，两人逐渐产生了感情。最终，莱昂为了救玛蒂尔达而牺牲了自己。'),
('千与千寻', '千と千尋の神隠し', 4.65, 1876543, '2001-07-20', 'Animation|Fantasy', '宫崎骏', '10岁的少女千寻与父母意外来到神灵世界，父母变成了猪。千寻在汤屋工作，遇到了白龙，经历了一系列奇幻冒险，最终成长为坚强的女孩，救出了父母。'),
('盗梦空间', 'Inception', 4.65, 1765432, '2010-07-16', 'Sci-Fi|Action', '克里斯托弗·诺兰', '多姆·柯布是一名盗梦者，能够进入他人的梦境窃取秘密。他接受了一项任务，不是窃取思想，而是植入思想。在执行任务的过程中，柯布必须面对自己的过去和内心的 guilt。'),
('星际穿越', 'Interstellar', 4.65, 1654321, '2014-11-07', 'Sci-Fi|Adventure', '克里斯托弗·诺兰', '在不远的未来，地球面临粮食危机。一组宇航员通过虫洞前往另一个星系，寻找人类新的家园。宇航员库珀在探索过程中，发现了关于爱的维度和时间的秘密。'),
('复仇者联盟4：终局之战', 'Avengers: Endgame', 4.60, 1543210, '2019-04-24', 'Sci-Fi|Action', '安东尼·罗素,乔·罗素', '复仇者联盟在灭霸的响指后损失惨重，剩余的英雄们制定了时间旅行计划，回到过去收集无限宝石，希望能够逆转灭霸的行为，拯救宇宙。'),
('流浪地球2', 'The Wandering Earth II', 4.55, 1432109, '2023-01-22', 'Sci-Fi|Adventure', '郭帆', '太阳即将膨胀为红巨星，人类启动了流浪地球计划，试图将地球推离太阳系。在这个过程中，人类面临着各种挑战和危机，包括人工智能的叛变和小行星撞击。');

INSERT IGNORE INTO ratings (user_id, movie_id, rating) VALUES
(2, 1, 5),
(2, 2, 4),
(2, 3, 5),
(3, 1, 5),
(3, 4, 4),
(3, 5, 5);