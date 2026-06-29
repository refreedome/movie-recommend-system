package com.example.movierecommendation.controller;

import com.example.movierecommendation.api.ApiResponse;
import com.example.movierecommendation.dto.LoginRequest;
import com.example.movierecommendation.dto.RegisterRequest;
import com.example.movierecommendation.model.User;
import com.example.movierecommendation.service.UserService;
import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/user")
public class AuthController {
    
    @Autowired
    private UserService userService;
    
    @Autowired
    private JwtUtil jwtUtil;
    
    @Autowired
    private PasswordEncoder passwordEncoder;
    
    // 用户注册
    @PostMapping("/register")
    public ApiResponse<?> register(@Validated @RequestBody RegisterRequest req) {
        if (userService.findByUsername(req.getUsername()) != null) {
            return ApiResponse.fail(400, "用户名已存在");
        }
        User user = new User();
        user.setUsername(req.getUsername());
        user.setPassword(passwordEncoder.encode(req.getPassword()));
        user.setEmail(req.getEmail());
        user.setPhone(req.getPhone());
        User savedUser = userService.addUser(user);
        return ApiResponse.success(savedUser);
    }
    
    // 用户登录
    @PostMapping("/login")
    public ApiResponse<?> login(@Validated @RequestBody LoginRequest req) {
        User user = userService.findByUsername(req.getUsername());
        if (user == null || !passwordEncoder.matches(req.getPassword(), user.getPassword())) {
            return ApiResponse.fail(401, "用户名或密码错误");
        }
        
        String token = jwtUtil.generateToken(user.getId(), user.getUsername());
        Map<String, Object> response = new HashMap<>();
        response.put("token", token);
        response.put("user", user);
        return ApiResponse.success(response);
    }
    
    // 获取用户信息
    @GetMapping("/info")
    public ApiResponse<?> getUserInfo(@RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            User user = userService.getUserById(userId);
            if (user != null) {
                return ApiResponse.success(user);
            }
            return ApiResponse.fail(404, "用户不存在");
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 修改用户信息
    @PutMapping("/info")
    public ApiResponse<?> updateUserInfo(@RequestHeader("Authorization") String token, @Validated @RequestBody com.example.movierecommendation.dto.UpdateEmailRequest req) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            User user = userService.getUserById(userId);
            if (user != null) {
                if (req.getEmail() != null && !req.getEmail().isEmpty()) user.setEmail(req.getEmail());
                if (req.getPhone() != null) user.setPhone(req.getPhone());
                if (req.getAvatar() != null) user.setAvatar(req.getAvatar());
                if (req.getNickname() != null) user.setNickname(req.getNickname());
                if (req.getBio() != null) user.setBio(req.getBio());
                User updatedUser = userService.updateUser(userId, user);
                return ApiResponse.success(updatedUser);
            }
            return ApiResponse.fail(404, "用户不存在");
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }

    @DeleteMapping("/delete")
    public ApiResponse<?> deleteMe(@RequestHeader("Authorization") String token) {
        try {
            Long userId = jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
            userService.deleteUser(userId);
            return ApiResponse.success("ok");
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
    
    // 用户登出
    @PostMapping("/logout")
    public ApiResponse<?> logout(@RequestHeader("Authorization") String token) {
        try {
            // 这里可以添加token黑名单逻辑，后续可以集成Redis
            // 暂时返回成功
            return ApiResponse.success("登出成功");
        } catch (Exception e) {
            return ApiResponse.fail(401, "无效token");
        }
    }
}