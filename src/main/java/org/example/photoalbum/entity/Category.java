package org.example.photoalbum.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "categories")
public class Category {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private boolean isSystem = false; // 是否系统默认
    private LocalDateTime createTime = LocalDateTime.now();
}