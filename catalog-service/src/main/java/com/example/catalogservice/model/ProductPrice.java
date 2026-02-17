package com.example.catalogservice.model;

import lombok.Data;
import org.springframework.data.annotation.Id;
import org.springframework.data.annotation.Transient;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
public class ProductPrice {

    @Id
    private String id;

    // Keep reverse link transient to avoid recursive Mongo mapping/index creation.
    @Transient
    private Product product;

    private BigDecimal price;

    private String currency;

    private PriceType priceType;

    private OffsetDateTime validFrom;

    private OffsetDateTime validTo;

    private OffsetDateTime createdAt;
}
