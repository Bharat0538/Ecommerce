package com.ecommerce.userservice.repository;

import com.ecommerce.userservice.model.UserPreferences;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserPreferencesRepository extends JpaRepository<UserPreferences, String> {
}
