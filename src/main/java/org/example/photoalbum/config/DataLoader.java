package org.example.photoalbum.config;

import org.example.photoalbum.entity.Category;
import org.example.photoalbum.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataLoader implements CommandLineRunner {

    @Autowired
    private CategoryRepository catRepo;

    @Override
    public void run(String... args) {
        if (catRepo.count() == 0) {
            Category c1 = new Category();
            c1.setName("旅行相册");
            c1.setSystem(true);
            catRepo.save(c1);

            Category c2 = new Category();
            c2.setName("家庭相册");
            c2.setSystem(true);
            catRepo.save(c2);
        }
    }
}