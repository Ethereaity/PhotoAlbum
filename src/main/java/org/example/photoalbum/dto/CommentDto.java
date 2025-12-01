package org.example.photoalbum.dto;

import lombok.Data;

@Data
public class CommentDto {
    private Long id;
    private String username;
    private String content;
    private String timeAgo;
    private boolean isOwner;
}