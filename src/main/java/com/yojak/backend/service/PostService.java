package com.yojak.backend.service;

import com.yojak.backend.dto.PostRequest;
import com.yojak.backend.dto.PostResponse;
import com.yojak.backend.entity.Post;
import com.yojak.backend.entity.User;
import com.yojak.backend.repository.CommentRepository;
import com.yojak.backend.repository.LikeRepository;
import com.yojak.backend.repository.PostRepository;
import com.yojak.backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.util.UUID;
import java.util.List;
import com.yojak.backend.dto.PagedResponse;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;


@Service
@RequiredArgsConstructor
public class PostService {

    private final PostRepository postRepository;
    private final UserRepository userRepository;
    private final LikeRepository likeRepository;
    private final CommentRepository commentRepository;

    public PostResponse createPost(PostRequest request, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (postRepository.existsBySlug(request.getSlug())) {
            throw new IllegalArgumentException("A post with this slug already exists");
        }

        Post post = new Post();
        post.setSlug(request.getSlug());
        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setFeaturedImage(request.getFeaturedImage());
        post.setStatus(request.getStatus());
        post.setUser(user);

        Post saved = postRepository.save(post);
        return toResponse(saved);
    }

    public PostResponse updatePost(String slug, PostRequest request, String userEmail) {
        Post post = postRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));

        assertOwnership(post, userEmail);

        post.setTitle(request.getTitle());
        post.setContent(request.getContent());
        post.setFeaturedImage(request.getFeaturedImage());
        post.setStatus(request.getStatus());

        Post saved = postRepository.save(post);
        return toResponse(saved);
    }

    public void deletePost(String slug, String userEmail) {
        Post post = postRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));

        assertOwnership(post, userEmail);

        postRepository.delete(post);
    }

    public PostResponse getPost(String slug) {
        Post post = postRepository.findBySlug(slug)
                .orElseThrow(() -> new IllegalArgumentException("Post not found"));
        return toResponse(post);
    }

    public List<PostResponse> getPosts(String status, String sortBy) {
        return getPosts(status, sortBy, null);
    }

    public List<PostResponse> getPosts(String status, String sortBy, Integer limit) {
        List<Post> posts;

        if (status == null) {
            posts = postRepository.findAll();
        } else if ("most_liked".equals(sortBy)) {
            posts = postRepository.findByStatusOrderByLikeCountDesc(status);
        } else if ("most_commented".equals(sortBy)) {
            posts = postRepository.findByStatusOrderByCommentCountDesc(status);
        } else {
            posts = postRepository.findByStatusOrderByCreatedAtDesc(status);
        }

        if (limit != null && limit > 0) {
            posts = posts.stream().limit(limit).toList();
        }

        return posts.stream().map(this::toResponse).toList();
    }

    public PagedResponse<PostResponse> getPostsPaged(String status, int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 50);

        Pageable pageable = PageRequest.of(
                safePage,
                safeSize,
                Sort.by(Sort.Direction.DESC, "createdAt").and(Sort.by("slug"))
        );

        Page<Post> result = postRepository.findByStatus(status, pageable);

        return new PagedResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.hasNext(),
                result.hasPrevious()
        );
    }

    private void assertOwnership(Post post, String userEmail) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (!post.getUser().getId().equals(user.getId())) {
            throw new SecurityException("You are not authorized to modify this post");
        }
    }

    public List<PostResponse> getPostsByUser(UUID userId, String sortBy) {
        List<Post> posts;

        if ("most_liked".equals(sortBy)) {
            posts = postRepository.findByUserIdOrderByLikeCountDesc(userId);
        } else if ("most_commented".equals(sortBy)) {
            posts = postRepository.findByUserIdOrderByCommentCountDesc(userId);
        } else {
            posts = postRepository.findByUserIdOrderByCreatedAtDesc(userId);
        }

        return posts.stream().map(this::toResponse).toList();
    }

    public List<PostResponse> searchPosts(String query) {
        return postRepository
                .findTop20ByStatusAndTitleContainingIgnoreCaseOrderByCreatedAtDesc("active", query)
                .stream()
                .map(this::toResponse)
                .toList();
    }



    public PostResponse toResponse(Post post) {

        long likeCount = likeRepository.countByPostSlug(post.getSlug());
        long commentCount = commentRepository.countByPostSlug(post.getSlug());

        User author = post.getUser();

        return new PostResponse(
                post.getSlug(),
                post.getTitle(),
                post.getContent(),
                post.getFeaturedImage(),
                post.getStatus(),

                author.getId(),
                author.getName(),
                author.getAvatar(),

                post.getCreatedAt(),
                post.getUpdatedAt(),

                likeCount,
                commentCount
        );
    }



}
