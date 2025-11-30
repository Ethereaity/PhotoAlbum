package org.example.photoalbum;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.domain.EntityScan;
import org.springframework.data.jpa.repository.config.EnableJpaRepositories;

@SpringBootApplication(scanBasePackages = "org.example.photoalbum")
@EntityScan("org.example.photoalbum.entity")
@EnableJpaRepositories("org.example.photoalbum.repository")
public class PhotoAlbumApplication {
    public static void main(String[] args) {
        SpringApplication.run(PhotoAlbumApplication.class, args);
    }
}