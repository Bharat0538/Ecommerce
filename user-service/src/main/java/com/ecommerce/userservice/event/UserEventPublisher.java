package com.ecommerce.userservice.event;

import com.ecommerce.userservice.model.User;

public interface UserEventPublisher {
    void publishUserRegistered(User user);
}
