package com.ecommerce.userservice.repository;

import com.ecommerce.userservice.model.Address;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AddressRepository extends JpaRepository<Address, String> {
    List<Address> findByUserUserId(String userId);
}
