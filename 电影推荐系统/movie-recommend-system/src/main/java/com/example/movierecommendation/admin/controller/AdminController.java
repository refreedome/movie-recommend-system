package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.Admin;
import com.example.movierecommendation.admin.service.AdminService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/admin")
public class AdminController {
    @Autowired
    private AdminService adminService;

    @PostMapping("/login")
    public Map<String, Object> login(@RequestBody Map<String, String> loginData) {
        Map<String, Object> result = new HashMap<>();
        String username = loginData.get("username");
        String password = loginData.get("password");

        Admin admin = adminService.login(username, password);
        if (admin != null) {
            result.put("code", 200);
            result.put("message", "登录成功");
            result.put("data", admin);
        } else {
            result.put("code", 401);
            result.put("message", "用户名或密码错误");
        }
        return result;
    }

    @GetMapping("/info/{username}")
    public Map<String, Object> info(@PathVariable String username) {
        Map<String, Object> result = new HashMap<>();
        Admin admin = adminService.findByUsername(username);
        if (admin != null) {
            result.put("code", 200);
            result.put("data", admin);
        } else {
            result.put("code", 404);
            result.put("message", "管理员不存在");
        }
        return result;
    }

    @PutMapping("/avatar")
    public Map<String, Object> updateAvatar(@RequestBody Map<String, String> requestData) {
        Map<String, Object> result = new HashMap<>();
        try {
            String username = requestData.get("username");
            String avatar = requestData.get("avatar");
            
            if (username == null || username.isEmpty()) {
                result.put("code", 400);
                result.put("message", "用户名不能为空");
                return result;
            }
            
            Admin admin = adminService.findByUsername(username);
            if (admin == null) {
                result.put("code", 404);
                result.put("message", "管理员不存在");
                return result;
            }
            
            admin.setAvatar(avatar);
            boolean success = adminService.updateAdmin(admin);
            
            if (success) {
                result.put("code", 200);
                result.put("message", "头像更新成功");
                result.put("avatar", avatar);
            } else {
                result.put("code", 500);
                result.put("message", "头像更新失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新失败: " + e.getMessage());
        }
        return result;
    }

    @PutMapping("/username")
    public Map<String, Object> updateUsername(@RequestBody Map<String, String> requestData) {
        Map<String, Object> result = new HashMap<>();
        try {
            String oldUsername = requestData.get("oldUsername");
            String newUsername = requestData.get("newUsername");
            
            if (oldUsername == null || oldUsername.isEmpty() || newUsername == null || newUsername.isEmpty()) {
                result.put("code", 400);
                result.put("message", "用户名不能为空");
                return result;
            }
            
            if (oldUsername.equals(newUsername)) {
                result.put("code", 400);
                result.put("message", "新用户名与旧用户名相同");
                return result;
            }
            
            boolean success = adminService.updateUsername(oldUsername, newUsername);
            
            if (success) {
                result.put("code", 200);
                result.put("message", "用户名更新成功");
                result.put("newUsername", newUsername);
            } else {
                result.put("code", 500);
                result.put("message", "用户名可能已存在或更新失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新失败: " + e.getMessage());
        }
        return result;
    }
}
