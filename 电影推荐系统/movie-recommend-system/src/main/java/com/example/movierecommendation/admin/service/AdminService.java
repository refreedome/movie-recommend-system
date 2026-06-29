package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Admin;
import com.example.movierecommendation.admin.mapper.AdminMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class AdminService {
    @Autowired
    private AdminMapper adminMapper;
    @Autowired
    private PasswordEncoder passwordEncoder;

    public Admin login(String username, String password) {
        Admin admin = adminMapper.findByUsername(username);
        if (admin != null && passwordEncoder.matches(password, admin.getPassword())) {
            return admin;
        }
        return null;
    }

    public Admin findByUsername(String username) {
        return adminMapper.findByUsername(username);
    }

    public boolean updateAdmin(Admin admin) {
        try {
            int rows = adminMapper.updateAvatar(admin);
            return rows > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updatePassword(String username, String newPassword) {
        try {
            Admin admin = adminMapper.findByUsername(username);
            if (admin == null) return false;
            admin.setPassword(passwordEncoder.encode(newPassword));
            return adminMapper.updateAvatar(admin) > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }

    public boolean updateUsername(String oldUsername, String newUsername) {
        try {
            Admin existing = adminMapper.findByUsername(newUsername);
            if (existing != null) {
                return false;
            }
            int rows = adminMapper.updateUsername(oldUsername, newUsername);
            return rows > 0;
        } catch (Exception e) {
            e.printStackTrace();
            return false;
        }
    }
}
