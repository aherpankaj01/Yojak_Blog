package com.yojak.backend.repository;

import com.yojak.backend.entity.Like;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface LikeRepository extends JpaRepository<Like, UUID> {

    long countByPostSlug(String postSlug);

    Optional<Like> findByPostSlugAndUserId(String postSlug, UUID userId);

    boolean existsByPostSlugAndUserId(String postSlug, UUID userId);

    @Query("SELECT l.post.slug, COUNT(l) FROM Like l WHERE l.post.slug IN :slugs GROUP BY l.post.slug")
    List<Object[]> countGroupedByPostSlugs(@Param("slugs") List<String> slugs);
}