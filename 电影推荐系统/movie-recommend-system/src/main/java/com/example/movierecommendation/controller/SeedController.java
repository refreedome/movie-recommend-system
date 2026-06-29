package com.example.movierecommendation.controller;

import com.example.movierecommendation.model.*;
import com.example.movierecommendation.repository.*;
import com.example.movierecommendation.service.AchievementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/seed")
public class SeedController {

    @Autowired private UserRepository userRepository;
    @Autowired private FriendRequestRepository friendRequestRepository;
    @Autowired private MessageRepository messageRepository;
    @Autowired private SquarePostRepository squarePostRepository;
    @Autowired private SquarePostCommentRepository postCommentRepository;
    @Autowired private AchievementService achievementService;
    @Autowired private MovieRepository movieRepository;
    @Autowired private com.example.movierecommendation.repository.RatingRepository ratingRepository;
    @Autowired private MovieCommentRepository movieCommentRepository;
    @Autowired private WatchlistItemRepository watchlistItemRepository;
    @Autowired private MovieListRepository movieListRepository;
    @Autowired private UserFollowRepository userFollowRepository;

    @PostMapping
    public Map<String, Object> seedAll(@RequestParam Long userId) {
        Map<String, Object> result = new HashMap<>();

        // 确保好友测试用户存在
        User friend1 = ensureUser("movie_fan_1");
        User friend2 = ensureUser("film_lover");
        User friend3 = ensureUser("cinephile");
        User current = userRepository.findById(userId).orElse(null);
        if (current == null) { result.put("error", "user not found"); return result; }

        // 添加好友关系
        addFriend(userId, friend1.getId());
        addFriend(userId, friend2.getId());
        addFriend(userId, friend3.getId());
        result.put("friends", 3);

        // 发几条消息
        sendMsg(friend1.getId(), userId, "嘿！最近看了什么好电影吗？");
        sendMsg(userId, friend1.getId(), "刚看完《星际穿越》，太震撼了！");
        sendMsg(friend1.getId(), userId, "那部确实经典！我推荐你看看《盗梦空间》");
        sendMsg(friend2.getId(), userId, "周末一起去看新上映的科幻片吧");
        sendMsg(userId, friend2.getId(), "好啊，听说《沙丘2》很不错");
        sendMsg(friend3.getId(), userId, "你的影评写得真好，关注你了");
        result.put("messages", 6);

        // 发几个广场帖子
        createPost(userId, "推荐几部烧脑的悬疑片", "最近迷上了悬疑片，求推荐！最好是那种看到最后恍然大悟的类型。我先来推荐几部：\n1. 《禁闭岛》— 结局太震撼了\n2. 《记忆碎片》— 诺兰的经典\n3. 《致命ID》— 多重人格的经典之作\n大家还有什么推荐的吗？", "ask");
        createPost(userId, "《奥本海默》深度影评", "诺兰又一次超越了自我。这部电影不仅仅是一部传记片，更是对人类命运的深刻思考。\n\n基里安·墨菲的表演入木三分，将奥本海默的内心挣扎表现得淋漓尽致。配乐更是点睛之笔，紧张感贯穿全片。\n\n唯一的小缺点是对女性角色的刻画略显单薄。但瑕不掩瑜，这绝对是今年最好的电影之一。", "review");
        createPost(userId, "你心中的最佳动画电影是？", "最近重温了几部经典动画，来聊聊大家心中的最佳动画电影。\n\n我个人最喜欢《千与千寻》，每次看都有不同的感悟。宫崎骏的想象力真是太丰富了。\n\n你们呢？", "discuss");
        createPost(friend1.getId(), "科幻电影推荐清单", "整理了一份我个人认为最值得看的科幻电影清单：\n1. 《2001太空漫游》\n2. 《银翼杀手》\n3. 《星际穿越》\n4. 《黑客帝国》\n5. 《降临》\n欢迎补充！", "recommend");
        createPost(friend2.getId(), "最近有什么好看的恐怖片？", "想找几部恐怖片看，但不想看那种纯靠 jump scare 的。有没有剧情好、氛围佳的推荐？", "ask");
        result.put("posts", 5);

        // 给帖子加评论
        List<SquarePost> posts = squarePostRepository.findAll();
        if (posts.size() >= 3) {
            addPostComment(posts.get(0).getId(), friend1.getId(), "推荐《看不见的客人》，西班牙悬疑片，结局反转太精彩了！");
            addPostComment(posts.get(0).getId(), friend2.getId(), "《消失的爱人》也很不错，看完怀疑人生");
            addPostComment(posts.get(1).getId(), friend2.getId(), "写得真好！诺兰的电影总是能引发思考");
            addPostComment(posts.get(1).getId(), friend3.getId(), "完全同意，配乐确实是点睛之笔");
            addPostComment(posts.get(2).getId(), friend3.getId(), "《机器人总动员》也很棒，虽然是动画但主题很深刻");
            result.put("comments", 5);
        }

        // 给帖子点赞
        for (SquarePost p : posts) {
            p.setLikes(new Random().nextInt(15) + 3);
            squarePostRepository.save(p);
        }

        // 添加一些评分和想看数据
        achievementService.checkAndUnlock(userId);
        result.put("achievements_checked", true);

        return result;
    }

    private User ensureUser(String username) {
        User u = userRepository.findByUsername(username);
        if (u == null) {
            u = new User();
            u.setUsername(username);
            u.setPassword("$2a$10$placeholder");
            u.setEmail(username + "@test.com");
            u = userRepository.save(u);
        }
        return u;
    }

    private void addFriend(Long userId1, Long userId2) {
        if (friendRequestRepository.findBySenderIdAndReceiverId(userId1, userId2).isEmpty()
                && friendRequestRepository.findBySenderIdAndReceiverId(userId2, userId1).isEmpty()) {
            FriendRequest req = new FriendRequest();
            req.setSenderId(userId1);
            req.setReceiverId(userId2);
            req.setStatus("accepted");
            friendRequestRepository.save(req);
        }
    }

    private void sendMsg(Long senderId, Long receiverId, String content) {
        Message msg = new Message();
        msg.setSenderId(senderId);
        msg.setReceiverId(receiverId);
        msg.setContent(content);
        msg.setIsRead(Math.random() > 0.5);
        messageRepository.save(msg);
    }

    private void createPost(Long userId, String title, String content, String postType) {
        SquarePost post = new SquarePost();
        post.setUserId(userId);
        post.setUsername(userRepository.findById(userId).map(User::getUsername).orElse("用户"));
        post.setTitle(title);
        post.setContent(content);
        post.setPostType(postType);
        post.setLikes(new Random().nextInt(10));
        post.setCommentCount(0);
        post.setIsAnonymous(false);
        squarePostRepository.save(post);
    }

    private void addPostComment(Long postId, Long userId, String content) {
        SquarePostComment c = new SquarePostComment();
        c.setPostId(postId);
        c.setUserId(userId);
        c.setUsername(userRepository.findById(userId).map(User::getUsername).orElse("用户"));
        c.setContent(content);
        postCommentRepository.save(c);
        SquarePost post = squarePostRepository.findById(postId).orElse(null);
        if (post != null) {
            post.setCommentCount((int) postCommentRepository.countByPostId(postId));
            squarePostRepository.save(post);
        }
    }
}
