package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.MovieListItem;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface MovieListItemRepository extends JpaRepository<MovieListItem, Long> {
    List<MovieListItem> findByListIdOrderBySortOrderAsc(Long listId);
    void deleteByListId(Long listId);
}

