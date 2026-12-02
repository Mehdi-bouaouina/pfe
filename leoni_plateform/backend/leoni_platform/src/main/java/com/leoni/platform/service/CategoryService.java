package com.leoni.platform.service;

import com.leoni.platform.entity.Category;
import com.leoni.platform.repository.CategoryRepository;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CategoryService {

    private final CategoryRepository repo;

    public CategoryService(CategoryRepository repo) {
        this.repo = repo;
    }

    public List<Category> findAll() {
        return repo.findAll();
    }

    public Category findById(Long id) {
        return repo.findById(id)
                .orElseThrow(() -> new RuntimeException("Category not found with id: " + id));
    }

    public Category create(Category category) {

        repo.findByNameIgnoreCase(category.getName()).ifPresent(c -> {
            throw new RuntimeException("Category name already exists: " + category.getName());
        });

        return repo.save(category);
    }

    public Category update(Long id, Category payload) {

        Category existing = findById(id);

        repo.findByNameIgnoreCase(payload.getName()).ifPresent(c -> {
            if (!c.getId().equals(id)) {
                throw new RuntimeException("Category name already exists: " + payload.getName());
            }
        });

        existing.setName(payload.getName());

        return repo.save(existing);
    }

    public void delete(Long id) {
        Category existing = findById(id);
        repo.delete(existing);
    }

    // مهم جدًا للـ Excel Import
    public Category getOrCreate(String name) {

        return repo.findByNameIgnoreCase(name)
                .orElseGet(() -> repo.save(new Category(null, name)));

    }
}