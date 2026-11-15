package com.yojak.backend.repository;

import com.yojak.backend.entity.Comment;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface CommentRepository extends JpaRepository<Comment, UUID> {

    List<Comment> findByPostSlugOrderByCreatedAtDesc(String postSlug);

    long countByPostSlug(String postSlug);

    @Query("SELECT c.post.slug, COUNT(c) FROM Comment c WHERE c.post.slug IN :slugs GROUP BY c.post.slug")
    List<Object[]> countGroupedByPostSlugs(@Param("slugs") List<String> slugs);
}