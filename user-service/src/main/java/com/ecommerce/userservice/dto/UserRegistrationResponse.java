package com.ecommerce.userservice.dto;

import lombok.Data;

@Data
public class UserRegistrationResponse {
    private String userId;
    private String email;
    private String message;
}
