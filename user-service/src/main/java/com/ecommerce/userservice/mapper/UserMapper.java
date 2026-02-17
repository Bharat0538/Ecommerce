package com.ecommerce.userservice.mapper;

import com.ecommerce.userservice.dto.UserProfile;
import com.ecommerce.userservice.model.User;
import org.springframework.stereotype.Component;

@Component
public class UserMapper {

    public UserProfile toUserProfile(User user) {
        if (user == null) {
            return null;
        }

        UserProfile userProfile = new UserProfile();
        userProfile.setUserId(user.getUserId());
        userProfile.setEmail(user.getEmail());
        userProfile.setFirstName(user.getFirstName());
        userProfile.setLastName(user.getLastName());
        userProfile.setPhoneNumber(user.getPhoneNumber());
        userProfile.setEmailVerified(user.isEmailVerified());
        userProfile.setPhoneVerified(user.isPhoneVerified());
        userProfile.setStatus(user.getStatus());
        userProfile.setCreatedAt(user.getCreatedAt());
        userProfile.setLastLoginAt(user.getLastLoginAt());

        return userProfile;
    }
}
