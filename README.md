# 电影推荐系统 (Movie Recommendation System)

一个基于 Spring Boot + React 的全栈电影推荐平台，集成多种推荐算法、社交功能、实时协同编辑和管理后台。

---

## 项目架构

```
电影推荐系统/
├── movie-recommend-system/   # Spring Boot 后端 (Java 11 + Maven)
├── web01/                    # React 前端用户端 (Vite + Ant Design)
├── sql/                      # 数据库脚本
└── 电影推荐系统/              # 辅助工具脚本 + 管理后台静态页面
```

### 技术栈

| 层级 | 技术 |
|------|------|
| 后端框架 | Spring Boot 2.7.15 |
| 数据库 | MySQL 8.0 |
| ORM | JPA (Hibernate) + MyBatis 双框架 |
| 安全认证 | Spring Security + JWT (jjwt 0.11.5) |
| 实时通信 | WebSocket (STOMP 协议) |
| 构建工具 | Maven |
| 工具库 | Lombok, Spring Validation, Actuator |
| 前端 | React 18 + Vite + Ant Design 5 + ECharts |
| 管理后台 | Vue 3 (CDN) + Element Plus + ECharts |
| AI 集成 | DeepSeek API |

---

## 功能模块

### 用户端

- **用户认证**：注册、登录、个人信息管理、JWT 无状态认证
- **个性化推荐**：基于混合推荐算法的电影推荐（协同过滤 + 基于内容 + 热门）
- **社交广场**：发帖、点赞、收藏、评论互动
- **影单系统**：创建/分享影单、邀请好友、实时协同编辑
- **关注系统**：关注/取关用户、好友管理
- **收藏与待看**：电影收藏夹、待看清单
- **反馈系统**：对推荐结果进行喜欢/不感兴趣的即时反馈
- **偏好调节**：手动调整推荐权重 α，管理兴趣标签
- **成就系统**：基于用户行为的徽章和成就
- **AI 助手**：集成 DeepSeek 大模型的智能电影问答
- **统计中心**：个人观影统计、评分分布可视化

### 管理后台

- **仪表盘**：用户数、电影数、评分数、推荐覆盖率概览
- **电影管理**：电影 CRUD、批量导入
- **用户管理**：用户列表、行为分析
- **评论管理**：评论审核、删除
- **算法配置**：动态调整推荐算法参数（α 权重、用户分组）
- **推荐评估**：准确率、召回率、覆盖率、新颖度四维评估
- **数据导入**：一键从 CSV 导入 MovieLens 数据集

---

## 推荐算法

### 算法架构

```
                    ┌─────────────────┐
                    │  用户评分数据     │
                    └────────┬────────┘
                             │
              ┌──────────────┼──────────────┐
              ▼                             ▼
   ┌──────────────────┐          ┌──────────────────┐
   │  User-Based CF   │          │ Content-Based    │
   │  (协同过滤)       │          │ (基于内容)        │
   │                  │          │                  │
   │ • Pearson 相似度 │          │ • 流派画像构建    │
   │ • Top-80 邻居    │          │ • 余弦相似度匹配  │
   │ • 时间衰减       │          │ • 置信度平滑      │
   │ • IUF 权重       │          │ • 时间衰减        │
   └────────┬─────────┘          └────────┬─────────┘
            │                             │
            └──────────────┬──────────────┘
                           ▼
              ┌────────────────────────┐
              │  Hybrid Recommendation │
              │  (混合推荐)             │
              │                        │
              │ • Rank Fusion 融合     │
              │ • 动态权重 α           │
              │ • 新颖度惩罚           │
              │ • 冷启动处理           │
              │ • 本地缓存 (30min)     │
              └────────────────────────┘
```

### 冷启动策略

- 新用户（评分 < 5 条）：推荐热门 + 高评分电影
- 使用加权评分公式：`score = avgRating × log(1 + ratingCount)`

### 评估体系

| 指标 | 说明 |
|------|------|
| 准确率 (Precision) | 推荐列表中相关电影占比 |
| 召回率 (Recall) | 相关电影被推荐的比例 |
| 覆盖率 (Coverage) | 推荐系统覆盖的电影种类占比 |
| 新颖度 (Novelty) | 推荐结果的惊喜度，惩罚热门偏见 |

---

## 数据库设计

### 核心表结构

| 表名 | 说明 | 关键字段 |
|------|------|----------|
| `movie` | 电影信息 | movieId, title, genres, average_rating, rating_count |
| `rating` | 用户评分 | user_id, movie_id, rating, timestamp |
| `user` | 用户账号 | username, password, email, user_group |
| `admin` | 管理员 | username, password, avatar |
| `comment` | 电影评论 | user_id, movie_id, content |
| `favorite` | 收藏记录 | user_id, movie_id |
| `algorithm_config` | 算法参数 | name, value, target_user_group |
| `evaluation_metrics` | 评估指标 | algorithm_type, precision, recall, coverage, novelty |
| `recommend_log` | 推荐日志 | user_id, movie_id, score, algorithm |

### ER 关系

```
user ──< rating >── movie
user ──< comment >── movie
user ──< favorite >── movie
user ──< recommend_log >── movie
admin ──< algorithm_config
```

---

## 快速开始

### 环境要求

- JDK 11+
- Maven 3.6+
- MySQL 8.0+
- Node.js 16+ (前端)

### 1. 数据库初始化

```bash
# 创建数据库
mysql -u root -p < sql/create_database.sql

# 导入表结构
mysql -u root -p movie_recommend < sql/schema_movie_recommend.sql

# (可选) 导入示例数据
mysql -u root -p movie_recommend < sql/data.sql
```

### 2. 启动后端

```bash
cd movie-recommend-system

# 修改 application.properties 中的数据库密码为你自己的密码
# spring.datasource.password=你的密码

# 启动项目
mvn spring-boot:run

# 或者打包运行
mvn clean package -DskipTests
java -jar target/movie-recommendation-backend-0.0.1-SNAPSHOT.jar
```

后端启动后访问：`http://localhost:8081`

### 3. 启动前端

```bash
cd web01
npm install
npm run dev
```

前端开发服务器默认运行在 `http://localhost:5173`

### 4. 管理后台

管理后台为纯静态页面，直接通过后端服务访问：

- 登录页：`http://localhost:8081/login.html`
- 仪表盘：`http://localhost:8081/dashboard.html`
- 电影管理：`http://localhost:8081/movies.html`
- 用户管理：`http://localhost:8081/users.html`
- 推荐管理：`http://localhost:8081/recommend.html`
- 算法配置：`http://localhost:8081/algorithm.html`
- 评论管理：`http://localhost:8081/comment-management.html`
- 评估中心：`http://localhost:8081/evaluation.html`

默认管理员账号：`admin` / `050511`

---

## API 概览

### 前台 API（`/api`）

| 方法 | 路径 | 说明 | 认证 |
|------|------|------|------|
| POST | `/api/user/register` | 用户注册 | 否 |
| POST | `/api/user/login` | 用户登录 | 否 |
| GET | `/api/user/info` | 获取用户信息 | 是 |
| PUT | `/api/user/info` | 修改用户信息 | 是 |
| DELETE | `/api/user/delete` | 删除账号 | 是 |
| GET | `/api/recommendations/personal` | 个性化推荐 | 是 |
| GET | `/api/recommendations/personal-with-reason` | 带理由的推荐 | 是 |
| GET | `/api/recommendations/hot` | 热门推荐 | 否 |
| POST | `/api/feedback` | 推荐反馈 | 是 |
| GET/POST | `/api/lists` | 影单列表/创建 | 是 |
| GET/POST | `/api/square/overview` | 广场帖子 | 否 |
| POST | `/api/ai/chat` | AI 对话 | 是 |
| GET/POST | `/api/follow` | 关注/取关 | 是 |
| GET | `/api/achievements` | 成就列表 | 是 |
| GET | `/api/stats` | 个人统计 | 是 |
| GET/POST | `/api/watchlist` | 待看清单 | 是 |

### 管理后台 API（`/admin`）

| 方法 | 路径 | 说明 |
|------|------|------|
| POST | `/admin/login` | 管理员登录 |
| GET | `/admin/movies` | 电影列表 |
| POST | `/admin/movies` | 添加电影 |
| PUT | `/admin/movies/{id}` | 更新电影 |
| DELETE | `/admin/movies/{id}` | 删除电影 |
| GET | `/admin/users` | 用户列表 |
| GET | `/admin/dashboard/stats` | 仪表盘统计 |
| GET | `/admin/algorithm/configs` | 算法配置 |
| PUT | `/admin/algorithm/configs/{id}` | 更新配置 |
| POST | `/admin/recommend/evaluate` | 执行评估 |
| GET | `/admin/recommend/logs` | 推荐日志 |

---

## 后端项目结构

```
src/main/java/com/example/movierecommendation/
├── MovieRecommendationBackendApplication.java  # 启动类
├── api/
│   └── ApiResponse.java                        # 统一响应格式
├── config/
│   ├── SecurityConfig.java                     # Spring Security 配置
│   ├── JwtAuthenticationFilter.java            # JWT 认证过滤器
│   ├── CorsConfig.java                         # 跨域配置
│   ├── WebSocketConfig.java                    # WebSocket 配置
│   ├── AdminDataSourceConfig.java              # 数据源配置
│   └── DeepSeekConfig.java                     # DeepSeek AI 配置
├── controller/          # 前台控制器 (21个)
│   ├── AuthController.java                     # 认证
│   ├── RecommendationController.java           # 推荐
│   ├── MovieController.java                    # 电影
│   ├── SocialController.java                   # 社交
│   ├── AiController.java                       # AI 对话
│   └── ...
├── service/             # 服务接口 + impl 实现
├── model/               # JPA 实体类 (19个)
├── repository/          # JPA 数据访问接口 (20个)
├── dto/                 # 数据传输对象 (12个)
├── util/
│   ├── JwtUtil.java                            # JWT 工具
│   └── DataImportUtil.java                     # 数据导入
└── admin/               # 管理后台模块
    ├── controller/      # 管理控制器 (8个)
    ├── service/         # 管理服务 + 推荐算法
    │   ├── HybridRecommendationService.java    # 混合推荐
    │   ├── UserBasedCFService.java             # 协同过滤
    │   ├── ContentBasedService.java            # 基于内容推荐
    │   ├── DashboardService.java               # 仪表盘
    │   └── evaluation/                         # 评估服务
    ├── mapper/           # MyBatis Mapper 接口 (10个)
    └── entity/           # MyBatis 实体类 (10个)
```

---

## 核心配置说明

### application.properties 关键配置

```properties
# 服务端口
server.port=8081

# 数据库连接
spring.datasource.url=jdbc:mysql://localhost:3306/movie_recommend?...
spring.datasource.username=root
spring.datasource.password=你的密码

# JPA 自动建表策略 (开发用 update，生产用 none 或 validate)
spring.jpa.hibernate.ddl-auto=update

# JWT 配置
jwt.secret=你的密钥
jwt.expiration=604800000

# MyBatis 配置
mybatis.mapper-locations=classpath:mapper/*.xml
mybatis.configuration.map-underscore-to-camel-case=true

# DeepSeek AI (可选)
deepseek.api.key=你的API密钥
deepseek.api.url=https://api.deepseek.com/v1
```

---

## 数据来源

项目兼容 [MovieLens](https://grouplens.org/datasets/movielens/) 数据集。首次启动时会自动检测数据库是否为空，若为空则通过 `DataImportUtil` 自动导入内置数据。

---

## 注意事项

1. `application.properties` 中默认包含示例数据库密码，部署前务必修改
2. 生产环境应将 `spring.jpa.hibernate.ddl-auto` 改为 `none` 或 `validate`
3. JWT 密钥应使用随机生成的高熵字符串，不要使用项目默认值
4. DeepSeek API Key 为可选配置，不配置时 AI 对话功能不可用但不会影响其他功能
5. WebSocket 端点 `/ws` 已配置 CORS 允许跨域

---

## License

MIT
