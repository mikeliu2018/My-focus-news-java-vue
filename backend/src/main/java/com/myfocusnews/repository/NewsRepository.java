package com.myfocusnews.repository;

import com.myfocusnews.model.News;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface NewsRepository extends JpaRepository<News, String>, JpaSpecificationExecutor<News> {

    @Query(value = "SELECT n.* FROM news n " +
            "JOIN news_fts ON n.rowid = news_fts.rowid " +
            "WHERE news_fts MATCH :ftsQuery " +
            "AND (:category IS NULL OR :category = '' OR n.category = :category) " +
            "AND ((:startDate IS NULL OR :startDate = '') OR (:endDate IS NULL OR :endDate = '') OR n.gmdate BETWEEN :startDate AND :endDate)",
            countQuery = "SELECT count(*) FROM news n " +
            "JOIN news_fts ON n.rowid = news_fts.rowid " +
            "WHERE news_fts MATCH :ftsQuery " +
            "AND (:category IS NULL OR :category = '' OR n.category = :category) " +
            "AND ((:startDate IS NULL OR :startDate = '') OR (:endDate IS NULL OR :endDate = '') OR n.gmdate BETWEEN :startDate AND :endDate)",
            nativeQuery = true)
    Page<News> searchByFts(
            @Param("ftsQuery") String ftsQuery,
            @Param("category") String category,
            @Param("startDate") String startDate,
            @Param("endDate") String endDate,
            Pageable pageable
    );

    // Legacy support for findAllByOrderByGmdateDesc (not pageable) if still needed
    List<News> findAllByOrderByGmdateDesc();

    long countByGmdateGreaterThan(String gmdate);
}
