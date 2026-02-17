package com.ecommerce.userservice.dto;

import lombok.Data;

@Data
public class TokenResponse {
    private String accessToken;
    private String tokenType = "Bearer";
    private long expiresIn;
}
