package com.example.movierecommendation.admin.service;

import com.example.movierecommendation.admin.entity.Favorite;
import com.example.movierecommendation.admin.mapper.FavoriteMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class FavoriteService {

    @Autowired
    private FavoriteMapper favoriteMapper;

    public boolean addFavorite(Long userId, Integer movieId, String favoriteName) {
        if (favoriteMapper.countByUserIdAndMovieId(userId, movieId) > 0) {
            return false;
        }
        Favorite favorite = new Favorite(userId, movieId, favoriteName);
        favorite.setCreateTime(LocalDateTime.now());
        int result = favoriteMapper.insert(favorite);
        return result > 0;
    }

    public boolean removeFavorite(Long userId, Integer movieId) {
        int result = favoriteMapper.deleteByUserIdAndMovieId(userId, movieId);
        return result > 0;
    }

    public List<Favorite> getUserFavorites(Long userId) {
        return favoriteMapper.selectByUserId(userId);
    }

    public List<Favorite> getUserFavoritesByName(Long userId, String favoriteName) {
        return favoriteMapper.selectByUserIdAndFavoriteName(userId, favoriteName);
    }

    public boolean isFavorite(Long userId, Integer movieId) {
        return favoriteMapper.countByUserIdAndMovieId(userId, movieId) > 0;
    }

    public boolean updateFavoriteName(Long favoriteId, String newFavoriteName) {
        int result = favoriteMapper.updateFavoriteName(favoriteId, newFavoriteName);
        return result > 0;
    }

    public int getUserFavoriteCount(Long userId) {
        return favoriteMapper.countByUserId(userId);
    }

    public Favorite getFavoriteById(Long id) {
        return favoriteMapper.selectById(id);
    }
}
