package org.example.photoalbum.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "photos")
public class Photo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String url;
    private String originalName;
    private String permission; // viewOnly, download, hidden
    private String tags; // 逗号分隔
    private boolean isDeleted = false;
    private LocalDateTime deleteTime;
    private LocalDateTime createTime = LocalDateTime.now();

    @ManyToOne
    private Album album;

    @ManyToOne
    private User user; // 上传者
}