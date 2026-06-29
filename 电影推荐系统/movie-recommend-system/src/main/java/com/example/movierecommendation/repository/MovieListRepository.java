package com.example.movierecommendation.repository;

import com.example.movierecommendation.model.MovieList;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MovieListRepository extends JpaRepository<MovieList, Long> {
    MovieList findByShareCode(String shareCode);
    List<MovieList> findByOwnerUserId(Long ownerUserId);

    long countByOwnerUserId(Long ownerUserId);

    // 查询用户作为成员被邀请加入的影单（members 字段是逗号分隔的ID字符串）
    @Query(value = "SELECT * FROM movie_list WHERE FIND_IN_SET(:userId, members) > 0", nativeQuery = true)
    List<MovieList> findByMemberUserId(@Param("userId") Long userId);

    @Query(value = "SELECT COUNT(*) FROM movie_list WHERE FIND_IN_SET(:userId, members) > 0", nativeQuery = true)
    long countByMemberUserId(@Param("userId") Long userId);
}
