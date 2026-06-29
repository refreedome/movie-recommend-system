package com.example.movierecommendation.service.impl;

import com.example.movierecommendation.config.DeepSeekConfig;
import com.example.movierecommendation.dto.AiChatResponse;
import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.service.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.*;
import java.util.stream.Collectors;

@Service
public class AiServiceImpl implements AiService {

    @Autowired private RestTemplate deepSeekRestTemplate;
    @Autowired private DeepSeekConfig deepSeekConfig;
    @Autowired private MovieRepository movieRepository;
    @Autowired private MovieCommentRepository movieCommentRepository;
    @Autowired private MovieListRepository movieListRepository;
    @Autowired private MovieListItemRepository movieListItemRepository;
    @Autowired private UserPreferenceService userPreferenceService;
    @Autowired private RecommendationService recommendationService;
    @Autowired private UserRepository userRepository;
    @Autowired private AiChatHistoryRepository aiChatHistoryRepository;

    private static final String MODEL = "deepseek-v4-pro";
    private static final String API_PATH = "/chat/completions";

    @Override
    public AiChatResponse chat(Long userId, String message) {
        // 1. 关键词预判意图
        String intent = detectIntent(message);

        // 2. 根据意图获取上下文数据
        Map<String, Object> context = buildContext(intent, userId, message);

        // 3. 尝试本地处理（不需要大模型即可完成的简单查询）
        AiChatResponse localResult = tryLocalHandle(intent, userId, message, context);
        if (localResult != null) return localResult;

        // 4. 构建 system prompt + 调用 DeepSeek
        String systemPrompt = buildSystemPrompt(intent, context, userId);
        String reply = callDeepSeek(systemPrompt, message);

        // 5. 保存对话历史
        saveHistory(userId, message, reply, intent);

        // 6. 构建响应
        Map<String, Object> data = extractData(intent, context, reply);
        return AiChatResponse.of(intent, reply, data.isEmpty() ? null : data);
    }

    // ======== 意图识别 ========
    private String detectIntent(String message) {
        String m = message.toLowerCase();
        if (containsAny(m, "推荐", "建议", "看什么", "推荐电影", "帮我找", "有什么好", "介绍几部"))
            return "recommend_movie";
        if (containsAny(m, "为什么推荐", "解释", "推荐理由", "凭什么", "为啥"))
            return "explain_recommendation";
        if (containsAny(m, "创建影单", "影单", "清单", "帮我做个", "帮我建", "创建一个"))
            return "create_list";
        if (containsAny(m, "评价", "评论", "大家说", "口碑", "如何", "怎么样", "好看吗"))
            return "summarize_comments";
        if (containsAny(m, "是谁", "哪年", "导演", "演员", "剧情", "简介", "什么时候", "多少分"))
            return "movie_info";
        return "general_chat";
    }

    private boolean containsAny(String text, String... keywords) {
        for (String kw : keywords) {
            if (text.contains(kw)) return true;
        }
        return false;
    }

    // ======== 构建上下文数据 ========
    private Map<String, Object> buildContext(String intent, Long userId, String message) {
        Map<String, Object> ctx = new HashMap<>();

        // 用户画像
        User user = userRepository.findById(userId).orElse(null);
        if (user != null) {
            ctx.put("username", user.getUsername());
            List<UserInterestTag> tags = userPreferenceService.computeDynamicTagWeights(userId);
            if (tags != null && !tags.isEmpty()) {
                ctx.put("interests", tags.stream()
                        .filter(t -> t.getWeight() != null && t.getWeight() > 0.2)
                        .sorted((a, b) -> Double.compare(b.getWeight(), a.getWeight()))
                        .limit(5)
                        .map(t -> t.getTagName() + "(" + String.format("%.2f", t.getWeight()) + ")")
                        .collect(Collectors.toList()));
            }
        }

        // 根据意图查询电影/评论数据
        switch (intent) {
            case "recommend_movie": {
                String keyword = extractMovieKeyword(message);
                String genre = extractGenre(message);
                List<Movie> movies = queryMovies(keyword, genre, 15);
                // 按类型无结果时回退到热门电影
                if (movies.isEmpty() && genre != null) {
                    movies = queryMovies(null, null, 15);
                }
                ctx.put("movies", movies.stream().map(this::movieToMap).collect(Collectors.toList()));
                break;
            }
            case "summarize_comments": {
                String movieName = extractMovieKeyword(message);
                Movie found = findMovie(movieName);
                if (found != null) {
                    List<MovieComment> comments = movieCommentRepository.findByMovieIdOrderByCreatedAtDesc(found.getId());
                    ctx.put("movieTitle", found.getTitle());
                    ctx.put("movieRating", found.getRating());
                    ctx.put("commentCount", comments.size());
                    ctx.put("sampleComments", comments.stream().limit(20)
                            .map(MovieComment::getContent).collect(Collectors.toList()));
                }
                break;
            }
            case "movie_info": {
                String movieName = extractMovieKeyword(message);
                Movie found = findMovie(movieName);
                if (found != null) {
                    ctx.put("movie", movieToMap(found));
                }
                break;
            }
        }

        ctx.put("totalMovies", movieRepository.count());
        return ctx;
    }

    private Map<String, Object> movieToMap(Movie m) {
        Map<String, Object> map = new HashMap<>();
        map.put("id", m.getId());
        map.put("title", m.getTitle());
        map.put("rating", m.getRating());
        map.put("ratingCount", m.getRatingCount());
        map.put("genres", m.getGenres());
        map.put("director", m.getDirector());
        map.put("actors", m.getActors());
        map.put("description", m.getDescription());
        map.put("year", m.getReleaseDate() != null && m.getReleaseDate().length() >= 4
                ? m.getReleaseDate().substring(0, 4) : null);
        return map;
    }

    private String extractMovieKeyword(String message) {
        // 提取引号中的电影名
        int start = message.indexOf("《");
        int end = message.indexOf("》");
        if (start >= 0 && end > start) return message.substring(start + 1, end);
        // 或者返回整个消息（AI会自行理解）
        return message.replaceAll("[？?！!。，,、]", " ").trim();
    }

    private static final Map<String, String> CN_TO_EN_GENRE = new HashMap<>();
    static {
        CN_TO_EN_GENRE.put("动作", "Action"); CN_TO_EN_GENRE.put("喜剧", "Comedy");
        CN_TO_EN_GENRE.put("剧情", "Drama"); CN_TO_EN_GENRE.put("科幻", "Sci-Fi");
        CN_TO_EN_GENRE.put("爱情", "Romance"); CN_TO_EN_GENRE.put("惊悚", "Thriller");
        CN_TO_EN_GENRE.put("悬疑", "Mystery"); CN_TO_EN_GENRE.put("恐怖", "Horror");
        CN_TO_EN_GENRE.put("动画", "Animation"); CN_TO_EN_GENRE.put("纪录片", "Documentary");
        CN_TO_EN_GENRE.put("战争", "War"); CN_TO_EN_GENRE.put("犯罪", "Crime");
        CN_TO_EN_GENRE.put("奇幻", "Fantasy"); CN_TO_EN_GENRE.put("冒险", "Adventure");
        CN_TO_EN_GENRE.put("音乐剧", "Musical"); CN_TO_EN_GENRE.put("西部", "Western");
        CN_TO_EN_GENRE.put("黑色电影", "Film-Noir"); CN_TO_EN_GENRE.put("儿童", "Children");
        CN_TO_EN_GENRE.put("治愈", "Drama"); CN_TO_EN_GENRE.put("轻松", "Comedy");
        CN_TO_EN_GENRE.put("搞笑", "Comedy"); CN_TO_EN_GENRE.put("感人", "Drama");
    }

    private String extractGenre(String message) {
        for (Map.Entry<String, String> e : CN_TO_EN_GENRE.entrySet()) {
            if (message.contains(e.getKey())) return e.getValue();
        }
        return null;
    }

    private Movie findMovie(String keyword) {
        List<Movie> results = movieRepository.findSuggestionsByTitleContaining(keyword,
                org.springframework.data.domain.PageRequest.of(0, 1));
        return results.isEmpty() ? null : results.get(0);
    }

    private List<Movie> queryMovies(String keyword, String genre, int limit) {
        // 只有短词（< 8字符）或《》中提取的词才当作电影名搜索，否则仅按类型筛选
        String searchKeyword = (keyword != null && keyword.length() < 8) ? keyword : null;
        org.springframework.data.domain.Pageable pageable =
                org.springframework.data.domain.PageRequest.of(0, limit,
                        org.springframework.data.domain.Sort.by(
                                org.springframework.data.domain.Sort.Direction.DESC, "rating"));
        return movieService.getMovies(searchKeyword, genre, pageable).getContent();
    }

    // ======== 本地处理 ========
    private AiChatResponse tryLocalHandle(String intent, Long userId, String message, Map<String, Object> ctx) {
        switch (intent) {
            case "explain_recommendation": {
                Movie found = findMovie(extractMovieKeyword(message));
                if (found != null) {
                    String reason = recommendationService.generateRecommendationReason(userId, found);
                    return AiChatResponse.of(intent,
                            "关于《" + found.getTitle() + "》的推荐理由：\n" + reason + "\n\n这部电影的评分是 ⭐" +
                                    (found.getRating() != null ? String.format("%.1f", found.getRating() * 2) : "N/A") +
                                    "，共有 " + (found.getRatingCount() != null ? found.getRatingCount() : 0) + " 人评分。");
                }
                break;
            }
            case "movie_info": {
                @SuppressWarnings("unchecked")
                Map<String, Object> movie = (Map<String, Object>) ctx.get("movie");
                if (movie != null) {
                    return AiChatResponse.of(intent,
                            "《" + movie.get("title") + "》\n" +
                                    "⭐ 评分：" + movie.get("rating") + " (" + movie.get("ratingCount") + "人评分)\n" +
                                    "🎬 类型：" + movie.get("genres") + "\n" +
                                    "🎥 导演：" + movie.get("director") + "\n" +
                                    "👥 主演：" + movie.get("actors") + "\n" +
                                    "📅 年份：" + movie.get("year") + "\n" +
                                    "📝 简介：" + movie.get("description"));
                }
                break;
            }
        }
        return null;
    }

    // ======== System Prompt 构建 ========
    @SuppressWarnings("unchecked")
    private String buildSystemPrompt(String intent, Map<String, Object> ctx, Long userId) {
        StringBuilder sb = new StringBuilder();
        sb.append("你是《电影推荐系统》的AI助手小影，专精于电影推荐、电影知识问答和观影建议。\n\n");

        // 上下文注入
        if (ctx.containsKey("username")) {
            sb.append("当前用户：").append(ctx.get("username")).append("\n");
        }
        if (ctx.containsKey("interests")) {
            sb.append("用户偏好：").append(ctx.get("interests")).append("\n");
        }

        switch (intent) {
            case "recommend_movie":
                sb.append("\n任务：为用户推荐电影。候选列表已包含真实电影数据。\n");
                sb.append("注意：类型标签为英文 (Sci-Fi=科幻, Drama=剧情, Comedy=喜剧, Action=动作, Romance=爱情, Thriller=惊悚, Mystery=悬疑, Horror=恐怖, Animation=动画, Documentary=纪录片, War=战争, Crime=犯罪, Fantasy=奇幻, Adventure=冒险)\n");
                sb.append("请从候选列表中选择与用户需求最匹配的电影（至少3部），为每部附上推荐理由。\n");
                sb.append("以自然语言回复，电影名用《》标注。不要输出JSON。\n\n");
                sb.append("候选列表：\n");
                List<Map<String, Object>> movies = (List<Map<String, Object>>) ctx.getOrDefault("movies", Collections.emptyList());
                for (int i = 0; i < Math.min(movies.size(), 15); i++) {
                    Map<String, Object> m = movies.get(i);
                    sb.append(String.format("%d. 《%s》 ⭐%.1f 类型:%s 年份:%s\n",
                            m.get("id"), m.get("title"), m.get("rating"), m.get("genres"), m.get("year")));
                }
                break;
            case "create_list":
                sb.append("\n任务：帮用户创建影单。回复JSON：\n");
                sb.append("{\"listName\":\"影单名称\",\"movies\":[{\"title\":\"电影名\",\"reason\":\"选择理由\"}],\"reply\":\"回复文本\"}\n");
                sb.append("注意：listName 应简洁明了（不超过20字），选择6-10部合适的电影。\n");
                break;
            case "summarize_comments":
                sb.append("\n任务：总结电影评论。回复JSON：\n");
                sb.append("{\"positiveKeywords\":[\"词1\"],\"negativeKeywords\":[\"词1\"],\"summary\":\"总结\",\"sentiment\":\"mostly_positive|mixed|mostly_negative\",\"reply\":\"自然语言回复\"}\n");
                if (ctx.containsKey("sampleComments")) {
                    sb.append("评论样本：\n");
                    List<String> samples = (List<String>) ctx.get("sampleComments");
                    for (String c : samples) {
                        sb.append("- ").append(c.length() > 100 ? c.substring(0, 100) + "..." : c).append("\n");
                    }
                }
                break;
            case "general_chat":
                sb.append("\n任务：以友好、专业的方式回答用户的电影相关问题。可以聊电影知识、推荐、行业趣闻等。\n");
                sb.append("数据库共有").append(ctx.get("totalMovies")).append("部电影，你可以据此提供帮助。\n");
                break;
            default:
                sb.append("\n任务：以友好、专业的方式回答用户问题。\n");
        }

        sb.append("\n回复要求：");
        sb.append("\n- 电影名使用《》格式");
        sb.append("\n- 回复简洁明了，不超过300字");
        sb.append("\n- 语气温暖友好，可以适当使用emoji");
        sb.append("\n- 如果用户的请求无法完成，如实告知原因");
        return sb.toString();
    }

    // ======== DeepSeek API 调用 ========
    @SuppressWarnings("unchecked")
    private String callDeepSeek(String systemPrompt, String userMessage) {
        try {
            Map<String, Object> body = new HashMap<>();
            body.put("model", MODEL);
            body.put("messages", List.of(
                    Map.of("role", "system", "content", systemPrompt),
                    Map.of("role", "user", "content", userMessage)
            ));
            body.put("temperature", 0.8);
            body.put("max_tokens", 1024);

            HttpEntity<Map<String, Object>> request = new HttpEntity<>(body, deepSeekConfig.buildHeaders());
            ResponseEntity<Map> response = deepSeekRestTemplate.exchange(
                    deepSeekConfig.getApiUrl() + API_PATH,
                    HttpMethod.POST,
                    request,
                    Map.class);

            Map<String, Object> responseBody = response.getBody();
            if (responseBody != null && responseBody.containsKey("choices")) {
                List<Map<String, Object>> choices = (List<Map<String, Object>>) responseBody.get("choices");
                if (!choices.isEmpty()) {
                    Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
                    String content = (String) message.get("content");
                    if (content != null && !content.isEmpty()) {
                        return content;
                    }
                    // reasoning model 可能 content 为空，尝试用 reasoning_content
                    String reasoning = (String) message.get("reasoning_content");
                    if (reasoning != null && !reasoning.isEmpty()) {
                        return reasoning;
                    }
                }
            }
            System.err.println("[AI] DeepSeek unexpected response: " + responseBody);
        } catch (Exception e) {
            System.err.println("[AI] DeepSeek API error: " + e.getMessage());
            e.printStackTrace();
            return "抱歉，AI 服务暂时不可用（" + e.getMessage() + "）。请稍后重试。";
        }
        return "抱歉，我暂时无法处理你的请求。";
    }

    // ======== 响应数据提取 ========
    @SuppressWarnings("unchecked")
    private Map<String, Object> extractData(String intent, Map<String, Object> ctx, String reply) {
        Map<String, Object> data = new HashMap<>();
        switch (intent) {
            case "recommend_movie": {
                List<Map<String, Object>> movies = (List<Map<String, Object>>) ctx.getOrDefault("movies", Collections.emptyList());
                if (!movies.isEmpty()) {
                    data.put("movies", movies.stream().limit(6).collect(Collectors.toList()));
                }
                break;
            }
            case "create_list": {
                // 尝试从回复中提取影单名并创建
                break;
            }
        }
        return data;
    }

    // ======== 历史保存 ========
    private void saveHistory(Long userId, String message, String reply, String intent) {
        try {
            AiChatHistory h = new AiChatHistory();
            h.setUserId(userId);
            h.setMessage(message);
            h.setReply(reply);
            h.setIntent(intent);
            aiChatHistoryRepository.save(h);
        } catch (Exception ignored) {}
    }

    // ======== AI 评论评分 ========
    @Override
    public Map<String, Object> scoreReview(String reviewText) {
        if (reviewText == null || reviewText.trim().isEmpty()) {
            Map<String, Object> result = new HashMap<>();
            result.put("star", 3);
            result.put("reason", "评论内容为空，默认中性评分");
            return result;
        }

        String systemPrompt = "你是一个电影评论情感分析助手。请分析以下用户评论，根据其情感态度和内容判断用户会给电影打几星（1-5星整数）。\n"
                + "评分标准：\n"
                + "5星：评论非常正面，用词如\"强烈推荐\"\"非常好看\"\"受益匪浅\"\"经典\"\"必看\"\n"
                + "4星：评论比较正面，用词如\"推荐\"\"不错\"\"值得一看\"\"好看\"\n"
                + "3星：评论中性或好坏参半，例如\"一般\"\"还行\"\"可以\"或无明显倾向\n"
                + "2星：评论比较负面，用词如\"不推荐\"\"不好看\"\"浪费时间\"\n"
                + "1星：评论非常负面，用词如\"烂片\"\"千万别看\"\"浪费生命\"\"差评\"\n\n"
                + "请只返回一个JSON对象，格式：{\"star\":数字,\"reason\":\"简短评分理由(20字以内)\"}，不要返回其他内容。";

        String reply = callDeepSeek(systemPrompt, reviewText);

        Map<String, Object> result = new HashMap<>();
        try {
            // 尝试从回复中提取JSON
            String json = reply.trim();
            if (json.contains("{")) {
                json = json.substring(json.indexOf("{"));
                json = json.substring(0, json.lastIndexOf("}") + 1);
            }
            com.fasterxml.jackson.databind.ObjectMapper mapper = new com.fasterxml.jackson.databind.ObjectMapper();
            Map<String, Object> parsed = mapper.readValue(json, Map.class);
            Object starObj = parsed.get("star");
            int star = starObj instanceof Number ? ((Number) starObj).intValue() : 3;
            if (star < 1) star = 1;
            if (star > 5) star = 5;
            result.put("star", star);
            result.put("reason", parsed.getOrDefault("reason", "AI评分"));
        } catch (Exception e) {
            // 解析失败时默认中性评分
            result.put("star", 3);
            result.put("reason", "AI评分暂时不可用");
        }
        return result;
    }

    // ======== 内部使用的 movieService 引用 ========
    @Autowired
    private MovieService movieService;
}
