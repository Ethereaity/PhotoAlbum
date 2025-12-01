package org.example.photoalbum.dto;

import lombok.Data;

@Data
public class RecycleItemDto {
    private Long id;
    private String name;
    private String type; // "album" or "photo"
    private String deleteTime;
    private String originalUrl;
}