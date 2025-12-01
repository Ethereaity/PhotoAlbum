package org.example.photoalbum.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "comments")
public class Comment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String content;
    private LocalDateTime createTime = LocalDateTime.now();

    @ManyToOne
    private User user;

    @ManyToOne
    @JsonIgnore
    private Post post;
}