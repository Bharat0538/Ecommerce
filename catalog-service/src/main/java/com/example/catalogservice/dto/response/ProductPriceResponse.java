package com.example.catalogservice.dto.response;

import com.example.catalogservice.model.PriceType;
import lombok.Data;

import java.math.BigDecimal;
import java.time.OffsetDateTime;

@Data
public class ProductPriceResponse {
    private String id;
    private BigDecimal price;
    private String currency;
    private PriceType priceType;
    private OffsetDateTime validFrom;
    private OffsetDateTime validTo;
}
