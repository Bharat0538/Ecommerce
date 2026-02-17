package com.example.catalogservice.dto.response;

import lombok.Data;

import java.util.Map;

@Data
public class CategoryResponse {
    private String id;
    private String parentId;
    private String name;
    private String slug;
    private String description;
    private Integer level;
    private String icon;
    private String imageUrl;
    private Boolean isActive;
    private Map<String, Object> metadata;
}
