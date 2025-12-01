package org.example.photoalbum.dto;

import lombok.Data;

@Data
public class CategoryDto {
    private Long id;
    private String name;
    private int albumCount;
    private String createTime;
    private boolean isSystem;
}