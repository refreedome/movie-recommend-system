# Spring Boot 架构学习提示词（基于电影推荐系统项目）

> 将本文件内容复制粘贴到 DeepSeek 网页端，逐章学习。建议每次只粘贴一个章节，深入理解后再继续下一章。


## 第一章：项目全景概览

```
我正在学习一个 Spring Boot 电影推荐系统项目，请帮我从零开始梳理整个 Spring Boot 架构。

我的项目基本信息：
- Spring Boot 2.7.15 + Java 11 + Maven
- 数据库：MySQL（使用 JPA + MyBatis 两种 ORM 框架）
- 安全框架：Spring Security + JWT
- 其他：WebSocket、Lombok、DeepSeek AI 集成

项目的包结构如下：
com.example.movierecommendation
├── MovieRecommendationBackendApplication.java  （启动类）
├── config/        （配置类：CORS、JWT过滤器、WebSocket、数据源）
├── controller/    （前端API控制器：Auth、Recommendation、Feedback等）
├── service/       （服务接口 + impl实现类）
├── model/         （JPA实体类：User、Movie、Rating等）
├── repository/    （JPA数据访问层）
├── dto/           （数据传输对象）
├── api/           （统一响应格式 ApiResponse）
├── util/          （工具类：JWT、数据导入）
└── admin/         （管理后台模块）
    ├── controller/  （Admin、Dashboard、Algorithm等管理控制器）
    ├── service/     （推荐算法：协同过滤、基于内容、混合推荐）
    ├── mapper/      （MyBatis Mapper接口）
    └── entity/      （MyBatis实体类）

请帮我解答以下问题：
1. Spring Boot 的启动流程是怎样的？@SpringBootApplication 注解做了什么？
2. 什么是分层架构（Controller → Service → Repository）？每一层的职责是什么？
3. config、model、dto、util 这些包各自的作用是什么？
4. 项目中同时使用了 JPA 和 MyBatis，为什么要这样做？它们各自的优缺点是什么？
5. 什么是依赖注入（@Autowired）？Spring 是如何管理对象的？
6. CommandLineRunner 接口的作用是什么？项目启动时做了什么事情？
```


## 第二章：Maven 与项目构建

```
我的项目使用 Maven 构建，pom.xml 的核心内容如下：

父项目：spring-boot-starter-parent 2.7.15
Java 版本：11

主要依赖：
- spring-boot-starter-web          （Web应用支持）
- spring-boot-starter-data-jpa     （JPA数据库操作）
- spring-boot-starter-security     （安全认证）
- spring-boot-starter-validation   （参数校验）
- spring-boot-starter-websocket    （WebSocket通信）
- spring-boot-starter-actuator     （应用监控）
- spring-boot-starter-test         （测试）
- mybatis-spring-boot-starter 2.3.2（MyBatis框架）
- mysql-connector-java 8.0.28      （MySQL驱动）
- jjwt-api/impl/jackson 0.11.5     （JWT令牌）
- lombok                           （代码简化）

请帮我解答：
1. Spring Boot Starter 是什么？它的设计思想是什么？（约定优于配置）
2. spring-boot-starter-parent 的作用是什么？它和普通 Maven 项目的区别？
3. Maven 的依赖传递和依赖管理机制是怎样的？
4. 哪些依赖的 scope 是 runtime？为什么？
5. lombok 的 optional=true 是什么意思？
6. spring-boot-maven-plugin 插件做了什么？如何用 Maven 打包和运行项目？
7. 如果我需要升级 Spring Boot 版本，应该怎么操作？需要注意什么？
```


## 第三章：配置文件详解

```
我的 application.properties 配置如下：

[数据库配置]
spring.datasource.url=jdbc:mysql://localhost:3306/movie_recommend?useUnicode=true&characterEncoding=UTF-8&...
spring.datasource.username=root
spring.datasource.password=050511
spring.datasource.driver-class-name=com.mysql.cj.jdbc.Driver

[JPA配置]
spring.jpa.hibernate.ddl-auto=update
spring.jpa.show-sql=false
spring.jpa.properties.hibernate.dialect=org.hibernate.dialect.MySQL5InnoDBDialect

[服务器配置]
server.port=8081
server.servlet.context-path=/
server.servlet.encoding.charset=UTF-8

[安全配置]
spring.security.user.name=admin
spring.security.user.password=050511

[JWT配置]
jwt.secret=movierecommendationdemosecretkey2026
jwt.expiration=604800000

[MyBatis配置]
mybatis.mapper-locations=classpath:mapper/*.xml
mybatis.type-aliases-package=com.example.movierecommendation.admin.entity
mybatis.configuration.map-underscore-to-camel-case=true

请帮我深度解析：
1. spring.datasource.url 中每个参数的含义是什么？（useSSL、serverTimezone、allowPublicKeyRetrieval等）
2. spring.jpa.hibernate.ddl-auto 有哪几种值？update 是什么意思？生产环境应该用什么？
3. Hibernate Dialect 是什么？为什么需要指定它？
4. server.port 和 server.servlet.context-path 的作用？
5. @Value 注解是如何读取配置文件中的值的？（结合 JwtUtil 中 @Value("${jwt.secret}") 讲解）
6. application.properties 和 application.yml 的区别？哪个更好？
7. 如何实现多环境配置？（dev、test、prod 环境切换）
8. MyBatis 的 map-underscore-to-camel-case 配置解决了什么问题？
9. 自定义配置项（如 jwt.secret）是如何被 Spring 管理的？
```


## 第四章：Spring Security 与 JWT 认证

```
我的项目中，认证流程如下：
1. 用户发送 POST /api/user/register 注册
2. 用户发送 POST /api/user/login 登录，获取 JWT Token
3. 后续请求在 Header 中携带 Authorization: Bearer <token>
4. JwtAuthenticationFilter 拦截所有请求，解析 Token 并设置安全上下文
5. Controller 中通过 @RequestHeader("Authorization") 手动解析 Token 获取用户ID

核心代码涉及：
- AuthController.java    （注册、登录、获取用户信息、登出）
- JwtUtil.java          （生成Token、解析Token、验证Token）
- JwtAuthenticationFilter.java （OncePerRequestFilter 过滤器）
- PasswordEncoder       （Spring Security 的密码加密器）

请帮我详细讲解：
1. 什么是认证（Authentication）和授权（Authorization）？它们的区别？
2. JWT 是什么？它的结构是怎样的？（Header、Payload、Signature）
3. JWT 的生成和验签流程是怎样的？为什么 JWT 是无状态的？
4. OncePerRequestFilter 是什么？它在 Spring Security 过滤器链中的位置？
5. SecurityContextHolder 是什么？它是如何存储认证信息的？
6. PasswordEncoder 为什么重要？为什么不能明文存储密码？BCrypt 的工作原理？
7. JWT Token 过期后应该怎么处理？Refresh Token 机制是怎样的？
8. 我这个项目中的 JWT 实现有什么安全隐患？如何改进？
9. @CrossOrigin 和 CorsConfig 的区别？我项目中为什么需要配置 CORS？
10. Spring Security 的配置方式有哪几种？（基于 WebSecurityConfigurerAdapter 的方式，以及最新 Spring Boot 3.x 的写法）
```


## 第五章：数据访问层 —— JPA vs MyBatis

```
我的项目同时使用了 JPA 和 MyBatis 两种 ORM 框架：

JPA 部分（用于前台业务）：
- model/ 包下的实体类（@Entity, @Table, @Id, @GeneratedValue）
- repository/ 包下的接口（继承 JpaRepository）
- 示例：UserRepository extends JpaRepository<User, Long>

MyBatis 部分（用于管理后台）：
- admin/entity/ 包下的实体类
- admin/mapper/ 包下的 Mapper 接口（@Mapper, @Select, @Insert, @Update）
- mapper/ 目录下的 XML 映射文件
- 示例：MovieMapper.java 使用注解写 SQL

请帮我深入讲解：
1. ORM 是什么？它解决了什么问题？
2. JPA 和 Hibernate 的关系是什么？
3. JpaRepository 提供了哪些内置方法？方法命名规则是怎样的？
4. @Entity、@Table、@Id、@GeneratedValue、@Column 等注解的含义？
5. @PrePersist 和 @PreUpdate 生命周期回调的作用？
6. MyBatis 的 @Mapper 注解做了什么？Mapper 接口是如何被动态代理的？
7. MyBatis 的 XML 映射和注解方式的优缺点对比？
8. 为什么我的项目要同时使用 JPA 和 MyBatis？什么场景适合 JPA？什么场景适合 MyBatis？
9. spring.jpa.hibernate.ddl-auto=update 自动建表机制是怎样工作的？
10. 什么是数据库连接池？Spring Boot 默认使用什么连接池？如何配置？
11. @Transactional 注解的作用？事务的传播机制是什么？
```


## 第六章：Controller 层与 RESTful API 设计

```
我的项目中有多种 Controller：

前台 API：
- AuthController         @RequestMapping("/api/user")       注册/登录/用户信息
- RecommendationController @RequestMapping("/api/recommendations") 推荐接口
- FeedbackController      @RequestMapping("/api/feedback")   反馈接口
- UserPreferenceController @RequestMapping("/api/preferences") 偏好设置

管理后台：
- AdminController         @RequestMapping("/admin")          管理员登录
- AdminMovieController    @RequestMapping("/admin/movies")   电影管理
- AdminDashboardController @RequestMapping("/admin/dashboard") 仪表盘

接口统一返回格式：
ApiResponse<T> { int code; String message; T data; }

请帮我详细讲解：
1. @RestController 和 @Controller 的区别？
2. @RequestMapping、@GetMapping、@PostMapping、@PutMapping、@DeleteMapping 的用法？
3. @PathVariable、@RequestParam、@RequestBody、@RequestHeader 的区别和适用场景？
4. RESTful API 设计规范是什么？如何设计一个好的 API URL？
5. 统一返回格式 ApiResponse 的好处是什么？实际项目中还需要考虑哪些？
6. @Validated 注解如何实现参数校验？（结合 @NotNull、@NotEmpty、@Email 等）
7. HTTP 状态码 200、400、401、403、404、500 各代表什么？如何正确使用？
8. 什么是全局异常处理？@ControllerAdvice 和 @ExceptionHandler 如何使用？
9. 我的项目中哪些地方缺少异常处理？如何改进？
10. 分页查询应该如何设计？（Pageable、分页参数、分页响应格式）
```


## 第七章：Service 层与业务逻辑

```
我的项目的 Service 层分为两部分：

前台 Service（接口+实现）：
- UserService / UserServiceImpl
- RecommendationService / (实现类)
- MovieService / MovieServiceImpl
- FeedbackService / FeedbackServiceImpl

管理后台 Service（直接实现类）：
- HybridRecommendationService  （混合推荐算法）
- UserBasedCFService           （基于用户的协同过滤）
- ContentBasedService          （基于内容的推荐）
- DashboardService
- EvaluationService / EvaluationServiceImpl

请帮我深入讲解：
1. 为什么要用接口+实现类的方式？什么时候需要接口？什么时候可以直接用类？
2. @Service 注解的作用？它和 @Component、@Repository、@Controller 的区别？
3. Spring 的依赖注入（DI）和控制反转（IoC）是什么？为什么要用 @Autowired？
4. 循环依赖是什么？如何解决？
5. @Transactional 应该放在 Controller 还是 Service？为什么？
6. 推荐算法中，HybridRecommendationService 是如何融合多个算法的？这种设计模式叫什么？
7. 服务层应该多"薄"？业务逻辑应该放在 Service 还是 Controller？
8. 单元测试怎么写？@MockBean 和 @SpringBootTest 如何使用？
```


## 第八章：推荐算法实现深入

```
我的项目实现了三种推荐算法：

1. User-Based Collaborative Filtering（基于用户的协同过滤）：
   - 使用 Pearson 相关系数计算用户相似度
   - 选取 Top-N 最相似用户
   - 基于邻居用户的评分预测目标用户对未评分电影的评分
   - 有时间衰减因子和显著性权重

2. Content-Based Filtering（基于内容的推荐）：
   - 基于电影流派（genres）构建用户画像
   - 使用加权偏好向量表示用户兴趣
   - 通过余弦相似度匹配候选电影
   - 包含时间衰减和置信度平滑

3. Hybrid Recommendation（混合推荐）：
   - 使用 Rank Fusion 方法融合 CF 和 CB 的排序结果
   - 动态权重 α 控制两种算法的贡献比例
   - 包含新颖性惩罚（Novelty Penalty）
   - 冷启动处理（Cold Start）——对新用户推荐热门电影
   - 本地缓存机制（ConcurrentHashMap，30分钟过期）

请帮我深入讲解：
1. 协同过滤算法的核心思想是什么？User-Based 和 Item-Based 的区别？
2. Pearson 相关系数如何计算？为什么需要它而不是简单的欧几里得距离？
3. 冷启动问题是什么？我的项目是如何处理的？还有哪些解决方案？
4. 混合推荐系统的设计模式有哪些？（加权、切换、级联、特征融合、Rank Fusion）
5. 推荐系统的评估指标有哪些？（准确率、召回率、覆盖率、新颖度）——我的项目中有对应的实现
6. ConcurrentHashMap 作为本地缓存的优缺点？Redis 缓存会更好吗？
7. 什么是矩阵分解（MF）？它和协同过滤有什么关系？
8. 时间衰减因子在我的项目中的作用？为什么要有它？
```


## 第九章：WebSocket 实时通信

```
我的项目配置了 WebSocket：

WebSocketConfig.java：
- @EnableWebSocketMessageBroker 启用消息代理
- 配置 /topic 为消息代理前缀
- 配置 /app 为应用消息前缀
- 注册 /ws 端点，支持 SockJS 降级

请帮我讲解：
1. WebSocket 是什么？它和 HTTP 的区别？
2. STOMP 协议是什么？为什么要在 WebSocket 之上使用它？
3. 消息代理（Message Broker）的作用？项目中用的简单代理和 RabbitMQ 等外部代理的区别？
4. /topic 和 /app 前缀的含义是什么？客户端如何订阅和发送消息？
5. SockJS 是什么？为什么需要它？
6. 在电影推荐系统中，WebSocket 可以用于哪些场景？（实时推荐推送、用户行为追踪等）
7. WebSocket 的安全性如何保障？
```


## 第十章：项目运行与部署

```
请帮我梳理这个项目的完整运行流程：

1. 项目是如何启动的？
   - MovieRecommendationBackendApplication.java 中的 main() 方法
   - SpringApplication.run() 做了什么？
   - CommandLineRunner 的 run() 方法什么时候执行？

2. 数据库如何准备？
   - 项目中有 sql/ 目录包含 create_database.sql、schema_*.sql、data.sql
   - resources 下也有 data.sql
   - spring.sql.init.mode=always 的含义？
   - ddl-auto=update 和 sql.init 的执行顺序？

3. 项目目录结构：
   - 电影推荐系统/
     ├── movie-recommend-system/（Spring Boot 后端）
     ├── web01/（前端？）
     ├── sql/（数据库脚本）
     └── 电影推荐系统/（可能是另一个模块？）

请帮我讲解：
1. Spring Boot 的自动配置原理是什么？@EnableAutoConfiguration 做了什么？
2. Spring Boot 的启动过程分哪几个阶段？（环境准备、上下文创建、Bean注册、自动配置等）
3. 如何用 mvn spring-boot:run 启动项目？
4. 如何打包成 jar 包并部署到服务器？
5. 内嵌 Tomcat 的作用？如何配置 Tomcat 参数？
6. Spring Boot Actuator 提供了哪些监控端点？如何使用？
7. 如何将项目部署到 Linux 服务器？（nohup、systemd、Docker）
8. 项目的日志配置如何优化？如何使用 logback？
9. 如何做健康检查和优雅关闭？
```


## 第十一章：面试高频考点总结

```
基于我这个电影推荐系统项目，请帮我总结以下面试高频问题的答案：

1. 请介绍一下你的项目架构？
2. 说说 Spring Boot 的自动配置原理？
3. Spring Security 的过滤器链是怎样工作的？
4. JWT 认证和 Session 认证的区别？各自优缺点？
5. JPA 和 MyBatis 的区别？你项目中为什么两个都用？
6. @Autowired 和 @Resource 的区别？
7. Spring Bean 的作用域有哪些？（singleton、prototype、request、session）
8. Spring 的事务管理是怎么实现的？@Transactional 失效的场景有哪些？
9. 什么是 AOP？Spring AOP 的原理是什么？
10. Spring MVC 的请求处理流程是怎样的？（DispatcherServlet → HandlerMapping → Controller → ViewResolver）
11. 如何保证接口的幂等性？
12. 如何防止 SQL 注入和 XSS 攻击？
13. 你的推荐算法的核心思想是什么？冷启动怎么解决？
14. MySQL 的索引优化你用过哪些？如何分析慢查询？
15. 你在项目中遇到的最大挑战是什么？怎么解决的？
```


## 使用建议

1. **按顺序学习**：从第一章到第十一章，循序渐进
2. **一次一章**：每次只粘贴一章到 DeepSeek，深入理解后再继续
3. **结合代码看**：将 DeepSeek 的回答与你的项目代码对照着看
4. **动手实践**：理解了原理后，尝试修改代码、添加新功能
5. **做笔记**：将关键知识点记录成自己的笔记
6. **模拟面试**：用第十一章的面试题自测，用口语化的方式讲出来

---

祝你学习顺利，早日找到满意的工作！
