package com.example.catalogservice.mapper;

import com.example.catalogservice.dto.request.ProductRequest;
import com.example.catalogservice.dto.response.ProductPriceResponse;
import com.example.catalogservice.dto.response.ProductResponse;
import com.example.catalogservice.model.Product;
import com.example.catalogservice.model.ProductPrice;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.factory.Mappers;

import java.util.List;

@Mapper(componentModel = "spring")
public interface ProductMapper {

    ProductMapper INSTANCE = Mappers.getMapper(ProductMapper.class);

    Product toEntity(ProductRequest request);

    @Mapping(source = "prices", target = "prices")
    ProductResponse toResponse(Product product);

    List<ProductPriceResponse> toPriceResponseList(List<ProductPrice> prices);
    
    ProductPriceResponse toPriceResponse(ProductPrice price);
}
