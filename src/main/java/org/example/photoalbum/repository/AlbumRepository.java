package org.example.photoalbum.repository;

import org.example.photoalbum.entity.Album;
import org.example.photoalbum.entity.Category;
import org.example.photoalbum.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface AlbumRepository extends JpaRepository<Album, Long> {
    List<Album> findByIsDeletedFalse(); // 全局可见

    List<Album> findByIsDeletedTrue(); // 全局回收站(admin)或需筛选

    List<Album> findByUserAndIsDeletedTrue(User user);

    List<Album> findByCategoryAndIsDeletedFalse(Category category);

    int countByCategoryAndIsDeletedFalse(Category category);
}