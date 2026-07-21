package com.blog.springblog.repository;

import com.blog.springblog.entity.Post;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

public interface PostRepository extends JpaRepository<Post, Long> {

    /**
     * 카테고리별 게시글 목록 (최신순)
     */
    Page<Post> findByCategoryOrderByCreatedAtDesc(String category, Pageable pageable);

    /**
     * 전체 게시글 목록 (최신순)
     */
    Page<Post> findAllByOrderByCreatedAtDesc(Pageable pageable);

    /**
     * 제목/내용 검색
     */
    @Query("SELECT p FROM Post p WHERE p.title LIKE %:keyword% OR p.content LIKE %:keyword% ORDER BY p.createdAt DESC")
    Page<Post> searchByKeyword(@Param("keyword") String keyword, Pageable pageable);

    /**
     * 카테고리 목록 (중복 제거)
     */
    @Query("SELECT DISTINCT p.category FROM Post p WHERE p.category IS NOT NULL ORDER BY p.category")
    List<String> findDistinctCategories();
}
