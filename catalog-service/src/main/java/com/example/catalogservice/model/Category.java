package com.example.catalogservice.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;

import java.util.Map;

@Data
@Document(collection = "categories")
public class Category {

    @Id
    private String id;

    @Indexed
    private String parentId;

    @Indexed
    private String name;

    @Indexed
    private String slug;

    private String description;

    private Integer level;

    private String icon;

    private String imageUrl;
    private Boolean isActive = true;

    private Map<String, Object> metadata;
}
