package com.example.catalogservice.controller;

import com.example.catalogservice.dto.request.CategoryRequest;
import com.example.catalogservice.dto.response.CategoryResponse;
import com.example.catalogservice.model.Category;
import com.example.catalogservice.repository.CategoryRepository;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/catalog/categories")
public class CategoryController {

    private final CategoryRepository categoryRepository;

    public CategoryController(CategoryRepository categoryRepository) {
        this.categoryRepository = categoryRepository;
    }

    @GetMapping
    public ResponseEntity<List<CategoryResponse>> getCategories(
            @RequestParam(required = false) Integer level,
            @RequestParam(required = false) String parentId) {
        List<Category> categories;
        if (level != null) {
            categories = categoryRepository.findByLevel(level);
        } else if (parentId != null) {
            categories = categoryRepository.findByParentId(parentId);
        } else {
            categories = categoryRepository.findAll();
        }
        return ResponseEntity.ok(categories.stream().map(this::toResponse).toList());
    }

    @PostMapping
    public ResponseEntity<CategoryResponse> createCategory(@RequestBody @Valid CategoryRequest request) {
        Category category = new Category();
        category.setName(request.getName());
        category.setSlug(request.getSlug());
        category.setDescription(request.getDescription());
        category.setParentId(request.getParentId());
        category.setLevel(request.getLevel());
        category.setIcon(request.getIcon());
        category.setImageUrl(request.getImageUrl());
        category.setIsActive(request.getIsActive());
        category.setMetadata(request.getMetadata());
        Category saved = categoryRepository.save(category);
        return ResponseEntity.status(HttpStatus.CREATED).body(toResponse(saved));
    }

    private CategoryResponse toResponse(Category category) {
        CategoryResponse response = new CategoryResponse();
        response.setId(category.getId());
        response.setParentId(category.getParentId());
        response.setName(category.getName());
        response.setSlug(category.getSlug());
        response.setDescription(category.getDescription());
        response.setLevel(category.getLevel());
        response.setIcon(category.getIcon());
        response.setImageUrl(category.getImageUrl());
        response.setIsActive(category.getIsActive());
        response.setMetadata(category.getMetadata());
        return response;
    }
}
