package org.example.photoalbum.dto;

import lombok.Data;

import java.util.List;

@Data
public class PostDto {
    private Long id;
    private String content;
    private List<String> images;
    private String username;
    private String userAvatar;
    private String timeAgo;
    private boolean isOwner;
    private int likeCount;
    private int commentCount;
    private boolean hasLiked;
    private List<CommentDto> comments;
}