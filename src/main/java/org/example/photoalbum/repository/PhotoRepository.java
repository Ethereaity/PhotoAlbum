package org.example.photoalbum.repository;

import org.example.photoalbum.entity.Album;
import org.example.photoalbum.entity.Photo;
import org.example.photoalbum.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface PhotoRepository extends JpaRepository<Photo, Long> {
    List<Photo> findByAlbumAndIsDeletedFalse(Album album);

    List<Photo> findByUserAndIsDeletedTrue(User user);

    List<Photo> findByAlbum(Album album);
}