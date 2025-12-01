package org.example.photoalbum.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "albums")
public class Album {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String description;
    private String coverUrl;
    private boolean isDeleted = false;
    private LocalDateTime deleteTime;
    private LocalDateTime createTime = LocalDateTime.now();

    @ManyToOne
    private Category category;

    @ManyToOne
    private User user;
}