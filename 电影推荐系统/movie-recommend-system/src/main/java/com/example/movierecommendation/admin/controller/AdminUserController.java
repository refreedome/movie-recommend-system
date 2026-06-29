package com.example.movierecommendation.admin.controller;

import com.example.movierecommendation.admin.entity.User;
import com.example.movierecommendation.admin.mapper.UserMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/admin/user")
public class AdminUserController {

    @Autowired
    private UserMapper userMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    @GetMapping("/list")
    public Map<String, Object> getUsers(@RequestParam(required = false) String keyword) {
        Map<String, Object> result = new HashMap<>();
        try {
            List<Map<String, Object>> users;
            if (keyword != null && !keyword.trim().isEmpty()) {
                users = userMapper.searchUsers(keyword.trim());
            } else {
                users = userMapper.findAllUsersWithStats();
            }

            result.put("code", 200);
            result.put("data", users);
            result.put("total", users.size());
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取用户列表失败: " + e.getMessage());
        }
        return result;
    }

    @GetMapping("/{id}")
    public Map<String, Object> getUserById(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            User user = userMapper.findById(id);
            if (user != null) {
                result.put("code", 200);
                result.put("data", user);
            } else {
                result.put("code", 404);
                result.put("message", "用户不存在");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "获取用户信息失败: " + e.getMessage());
        }
        return result;
    }

    @PostMapping("/add")
    public Map<String, Object> createUser(@RequestBody Map<String, Object> userData) {
        Map<String, Object> result = new HashMap<>();
        try {
            String username = (String) userData.get("username");
            String password = (String) userData.get("password");
            String email = (String) userData.get("email");

            if (username == null || username.trim().isEmpty()) {
                result.put("code", 400);
                result.put("message", "用户名不能为空");
                return result;
            }

            if (password == null || password.trim().isEmpty()) {
                result.put("code", 400);
                result.put("message", "密码不能为空");
                return result;
            }

            User existingUser = userMapper.findByUsername(username);
            if (existingUser != null) {
                result.put("code", 400);
                result.put("message", "用户名已存在");
                return result;
            }

            User newUser = new User();
            newUser.setUsername(username);
            newUser.setPassword(passwordEncoder.encode(password));
            newUser.setEmail(email);

            int rows = userMapper.insert(newUser);
            if (rows > 0) {
                result.put("code", 200);
                result.put("message", "用户创建成功");
                result.put("data", newUser);
            } else {
                result.put("code", 500);
                result.put("message", "用户创建失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "创建用户失败: " + e.getMessage());
        }
        return result;
    }

    @PutMapping("/update/{id}")
    public Map<String, Object> updateUser(@PathVariable Long id, @RequestBody Map<String, Object> userData) {
        Map<String, Object> result = new HashMap<>();
        try {
            User existingUser = userMapper.findById(id);
            if (existingUser == null) {
                result.put("code", 404);
                result.put("message", "用户不存在");
                return result;
            }

            String username = (String) userData.get("username");
            String email = (String) userData.get("email");
            String userGroup = (String) userData.get("user_group");

            if (username != null && !username.equals(existingUser.getUsername())) {
                User duplicateUser = userMapper.findByUsername(username);
                if (duplicateUser != null && !duplicateUser.getId().equals(id)) {
                    result.put("code", 400);
                    result.put("message", "用户名已存在");
                    return result;
                }
                existingUser.setUsername(username);
            }

            if (email != null) {
                existingUser.setEmail(email);
            }

            if (userGroup != null) {
                existingUser.setUserGroup(userGroup);
            }

            int rows = userMapper.update(existingUser);
            if (rows > 0) {
                result.put("code", 200);
                result.put("message", "用户更新成功");
            } else {
                result.put("code", 500);
                result.put("message", "用户更新失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "更新用户失败: " + e.getMessage());
        }
        return result;
    }

    @DeleteMapping("/delete/{id}")
    public Map<String, Object> deleteUser(@PathVariable Long id) {
        Map<String, Object> result = new HashMap<>();
        try {
            User existingUser = userMapper.findById(id);
            if (existingUser == null) {
                result.put("code", 404);
                result.put("message", "用户不存在");
                return result;
            }

            int rows = userMapper.deleteById(id);
            if (rows > 0) {
                result.put("code", 200);
                result.put("message", "用户删除成功");
            } else {
                result.put("code", 500);
                result.put("message", "用户删除失败");
            }
        } catch (Exception e) {
            result.put("code", 500);
            result.put("message", "删除用户失败: " + e.getMessage());
        }
        return result;
    }
}
