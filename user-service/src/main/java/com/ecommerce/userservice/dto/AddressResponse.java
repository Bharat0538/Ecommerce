package com.ecommerce.userservice.dto;

import com.ecommerce.userservice.model.enums.AddressType;
import lombok.Data;
import java.math.BigDecimal;

@Data
public class AddressResponse {
    private String addressId;
    private AddressType addressType;
    private boolean isDefault;
    private String fullName;
    private String phoneNumber;
    private String addressLine1;
    private String addressLine2;
    private String city;
    private String state;
    private String postalCode;
    private String country;
    private String landmark;
    private BigDecimal latitude;
    private BigDecimal longitude;
}
