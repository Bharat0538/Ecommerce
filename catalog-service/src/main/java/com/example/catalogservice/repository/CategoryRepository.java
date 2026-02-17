package com.example.catalogservice.repository;

import com.example.catalogservice.model.Category;
import org.springframework.data.mongodb.repository.MongoRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CategoryRepository extends MongoRepository<Category, String> {
    List<Category> findByLevel(Integer level);
    List<Category> findByParentId(String parentId);
}
