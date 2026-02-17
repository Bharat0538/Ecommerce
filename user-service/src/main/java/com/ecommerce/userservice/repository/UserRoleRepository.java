package com.ecommerce.userservice.repository;

import com.ecommerce.userservice.model.UserRole;
import com.ecommerce.userservice.model.UserRoleId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRoleRepository extends JpaRepository<UserRole, UserRoleId> {
}
