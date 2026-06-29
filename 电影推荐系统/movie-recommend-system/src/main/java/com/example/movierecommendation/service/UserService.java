package com.example.movierecommendation.service;

import com.example.movierecommendation.model.User;
import java.util.List;

public interface UserService {
    List<User> getUsers(String keyword);
    User getUserById(Long id);
    User addUser(User user);
    User updateUser(Long id, User user);
    void deleteUser(Long id);
    User findByUsername(String username);
}