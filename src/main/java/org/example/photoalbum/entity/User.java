package org.example.photoalbum.entity;

import jakarta.persistence.*;
import lombok.Data;

import java.time.LocalDateTime;

@Data
@Entity
@Table(name = "users")
public class User {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(unique = true)
    private String username;

    private String password;
    private String email;
    private String phone;
    private String firstName;
    private String lastName;
    private String bio;
    private String role; // ROLE_USER, ROLE_ADMIN
    private String avatar;
    private boolean enabled = true;
    private LocalDateTime createTime = LocalDateTime.now();
}