package com.ecommerce.userservice.dto;

import com.ecommerce.userservice.model.enums.UserStatus;
import lombok.Data;
import java.time.OffsetDateTime;

@Data
public class UserProfile {
    private String userId;
    private String email;
    private String firstName;
    private String lastName;
    private String phoneNumber;
    private boolean emailVerified;
    private boolean phoneVerified;
    private UserStatus status;
    private OffsetDateTime createdAt;
    private OffsetDateTime lastLoginAt;
}
