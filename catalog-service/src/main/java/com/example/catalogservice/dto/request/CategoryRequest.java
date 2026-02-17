package com.example.catalogservice.dto.request;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

import java.util.Map;

@Data
public class CategoryRequest {
    @NotBlank
    private String name;

    private String slug;
    private String description;
    private String parentId;

    @NotNull
    private Integer level;

    private String icon;
    private String imageUrl;
    private Boolean isActive = true;
    private Map<String, Object> metadata;
}
