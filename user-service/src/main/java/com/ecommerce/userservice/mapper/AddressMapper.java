package com.ecommerce.userservice.mapper;

import com.ecommerce.userservice.dto.AddressResponse;
import com.ecommerce.userservice.model.Address;
import org.springframework.stereotype.Component;

@Component
public class AddressMapper {

    public AddressResponse toAddressResponse(Address address) {
        if (address == null) {
            return null;
        }

        AddressResponse response = new AddressResponse();
        response.setAddressId(address.getAddressId());
        response.setAddressType(address.getAddressType());
        response.setDefault(address.isDefault());
        response.setFullName(address.getFullName());
        response.setPhoneNumber(address.getPhoneNumber());
        response.setAddressLine1(address.getAddressLine1());
        response.setAddressLine2(address.getAddressLine2());
        response.setCity(address.getCity());
        response.setState(address.getState());
        response.setPostalCode(address.getPostalCode());
        response.setCountry(address.getCountry());
        response.setLandmark(address.getLandmark());
        response.setLatitude(address.getLatitude());
        response.setLongitude(address.getLongitude());

        return response;
    }
}
