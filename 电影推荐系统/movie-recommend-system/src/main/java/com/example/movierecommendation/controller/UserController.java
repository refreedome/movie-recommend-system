package com.example.movierecommendation.controller;

import com.example.movierecommendation.util.JwtUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.*;
import com.example.movierecommendation.model.User;
import com.example.movierecommendation.service.UserService;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class UserController {

    @Autowired
    private UserService userService;
    @Autowired
    private JwtUtil jwtUtil;
    @Autowired
    private PasswordEncoder passwordEncoder;

    private Long uid(String token) {
        return jwtUtil.getUserIdFromToken(token.replace("Bearer ", ""));
    }

    @GetMapping("/list")
    public ResponseEntity<?> getUserList(@RequestHeader(value = "Authorization", required = false) String token,
                                         @RequestParam(required = false) String keyword) {
        if (token == null || token.isEmpty()) return ResponseEntity.status(401).body("未登录");
        List<User> users = userService.getUsers(keyword);
        users.forEach(u -> u.setPassword(null));
        return ResponseEntity.ok(users);
    }

    @GetMapping("/{id}")
    public ResponseEntity<?> getUserById(@RequestHeader(value = "Authorization", required = false) String token,
                                         @PathVariable Long id) {
        if (token == null || token.isEmpty()) return ResponseEntity.status(401).body("未登录");
        User user = userService.getUserById(id);
        if (user != null) {
            user.setPassword(null);
            return ResponseEntity.ok(user);
        }
        return ResponseEntity.status(404).body("User not found");
    }

    @PostMapping("/add")
    public ResponseEntity<?> addUser(@RequestHeader(value = "Authorization", required = false) String token,
                                     @RequestParam String username,
                                     @RequestParam String password,
                                     @RequestParam String email) {
        if (token == null || token.isEmpty()) return ResponseEntity.status(401).body("未登录");
        User user = new User();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(password));
        user.setEmail(email);
        User savedUser = userService.addUser(user);
        savedUser.setPassword(null);
        return ResponseEntity.ok(savedUser);
    }

    @PutMapping("/update/{id}")
    public ResponseEntity<?> updateUser(@RequestHeader(value = "Authorization", required = false) String token,
                                        @PathVariable Long id,
                                        @RequestBody Map<String, String> body) {
        if (token == null || token.isEmpty()) return ResponseEntity.status(401).body("未登录");
        User existing = userService.getUserById(id);
        if (existing == null) return ResponseEntity.status(404).body("User not found");
        if (body.containsKey("username")) existing.setUsername(body.get("username"));
        if (body.containsKey("email")) existing.setEmail(body.get("email"));
        if (body.containsKey("phone")) existing.setPhone(body.get("phone"));
        if (body.containsKey("userGroup")) existing.setUserGroup(body.get("userGroup"));
        if (body.containsKey("password") && !body.get("password").isEmpty()) {
            existing.setPassword(passwordEncoder.encode(body.get("password")));
        }
        User updated = userService.updateUser(id, existing);
        if (updated != null) {
            updated.setPassword(null);
            return ResponseEntity.ok(updated);
        }
        return ResponseEntity.status(404).body("User not found");
    }

    @DeleteMapping("/delete/{id}")
    public ResponseEntity<?> deleteUser(@RequestHeader(value = "Authorization", required = false) String token,
                                        @PathVariable Long id) {
        if (token == null || token.isEmpty()) return ResponseEntity.status(401).body("未登录");
        userService.deleteUser(id);
        return ResponseEntity.ok().body("User deleted successfully");
    }
}