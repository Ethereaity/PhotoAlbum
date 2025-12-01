package org.example.photoalbum.repository;

import org.example.photoalbum.entity.Post;
import org.example.photoalbum.entity.PostLike;
import org.example.photoalbum.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface PostLikeRepository extends JpaRepository<PostLike, Long> {
    Optional<PostLike> findByUserAndPost(User user, Post post);

    int countByPost(Post post);
}