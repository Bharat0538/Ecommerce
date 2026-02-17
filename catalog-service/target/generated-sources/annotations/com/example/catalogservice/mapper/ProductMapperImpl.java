package com.example.catalogservice.mapper;

import com.example.catalogservice.dto.request.ProductRequest;
import com.example.catalogservice.dto.response.ProductPriceResponse;
import com.example.catalogservice.dto.response.ProductResponse;
import com.example.catalogservice.model.Product;
import com.example.catalogservice.model.ProductPrice;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.processing.Generated;
import org.springframework.stereotype.Component;

@Generated(
    value = "org.mapstruct.ap.MappingProcessor",
    date = "2026-02-15T14:43:25+0530",
    comments = "version: 1.5.5.Final, compiler: javac, environment: Java 23.0.2 (Homebrew)"
)
@Component
public class ProductMapperImpl implements ProductMapper {

    @Override
    public Product toEntity(ProductRequest request) {
        if ( request == null ) {
            return null;
        }

        Product product = new Product();

        product.setSku( request.getSku() );
        product.setName( request.getName() );
        product.setShortDescription( request.getShortDescription() );
        product.setLongDescription( request.getLongDescription() );
        product.setCategoryId( request.getCategoryId() );
        product.setBrandId( request.getBrandId() );
        product.setStatus( request.getStatus() );
        Map<String, Object> map = request.getAttributes();
        if ( map != null ) {
            product.setAttributes( new LinkedHashMap<String, Object>( map ) );
        }
        List<Map<String, Object>> list = request.getMedia();
        if ( list != null ) {
            product.setMedia( new ArrayList<Map<String, Object>>( list ) );
        }
        Map<String, Object> map1 = request.getMetadata();
        if ( map1 != null ) {
            product.setMetadata( new LinkedHashMap<String, Object>( map1 ) );
        }

        return product;
    }

    @Override
    public ProductResponse toResponse(Product product) {
        if ( product == null ) {
            return null;
        }

        ProductResponse productResponse = new ProductResponse();

        productResponse.setPrices( toPriceResponseList( product.getPrices() ) );
        productResponse.setId( product.getId() );
        productResponse.setSku( product.getSku() );
        productResponse.setName( product.getName() );
        productResponse.setShortDescription( product.getShortDescription() );
        productResponse.setLongDescription( product.getLongDescription() );
        productResponse.setCategoryId( product.getCategoryId() );
        productResponse.setBrandId( product.getBrandId() );
        productResponse.setStatus( product.getStatus() );
        productResponse.setVersion( product.getVersion() );
        Map<String, Object> map = product.getAttributes();
        if ( map != null ) {
            productResponse.setAttributes( new LinkedHashMap<String, Object>( map ) );
        }
        List<Map<String, Object>> list1 = product.getMedia();
        if ( list1 != null ) {
            productResponse.setMedia( new ArrayList<Map<String, Object>>( list1 ) );
        }
        Map<String, Object> map1 = product.getMetadata();
        if ( map1 != null ) {
            productResponse.setMetadata( new LinkedHashMap<String, Object>( map1 ) );
        }
        productResponse.setCreatedAt( product.getCreatedAt() );
        productResponse.setUpdatedAt( product.getUpdatedAt() );

        return productResponse;
    }

    @Override
    public List<ProductPriceResponse> toPriceResponseList(List<ProductPrice> prices) {
        if ( prices == null ) {
            return null;
        }

        List<ProductPriceResponse> list = new ArrayList<ProductPriceResponse>( prices.size() );
        for ( ProductPrice productPrice : prices ) {
            list.add( toPriceResponse( productPrice ) );
        }

        return list;
    }

    @Override
    public ProductPriceResponse toPriceResponse(ProductPrice price) {
        if ( price == null ) {
            return null;
        }

        ProductPriceResponse productPriceResponse = new ProductPriceResponse();

        productPriceResponse.setId( price.getId() );
        productPriceResponse.setPrice( price.getPrice() );
        productPriceResponse.setCurrency( price.getCurrency() );
        productPriceResponse.setPriceType( price.getPriceType() );
        productPriceResponse.setValidFrom( price.getValidFrom() );
        productPriceResponse.setValidTo( price.getValidTo() );

        return productPriceResponse;
    }
}
