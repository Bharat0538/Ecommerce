package com.example.catalogservice.service;

import com.example.catalogservice.dto.request.ProductRequest;
import com.example.catalogservice.dto.response.ProductResponse;
import com.example.catalogservice.event.ProductEventPublisher;
import com.example.catalogservice.mapper.ProductMapper;
import com.example.catalogservice.model.Product;
import com.example.catalogservice.model.ProductPrice;
import com.example.catalogservice.model.ProductStatus;
import com.example.catalogservice.repository.ProductRepository;
import org.bson.types.ObjectId;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

@Service
public class ProductServiceImpl implements ProductService {

    private static final Logger log = LoggerFactory.getLogger(ProductServiceImpl.class);

    private final ProductRepository productRepository;
    private final ProductMapper productMapper;
    private final MongoTemplate mongoTemplate;
    private final ProductEventPublisher productEventPublisher;

    public ProductServiceImpl(ProductRepository productRepository,
                              ProductMapper productMapper,
                              MongoTemplate mongoTemplate,
                              @Autowired(required = false) ProductEventPublisher productEventPublisher) {
        this.productRepository = productRepository;
        this.productMapper = productMapper;
        this.mongoTemplate = mongoTemplate;
        this.productEventPublisher = productEventPublisher;
    }

    @Override
    public Page<ProductResponse> getProducts(String categoryId,
                                             String brandId,
                                             BigDecimal minPrice,
                                             BigDecimal maxPrice,
                                             ProductStatus status,
                                             String sort,
                                             Pageable pageable) {
        Query query = new Query();
        List<Criteria> filters = new ArrayList<>();

        if (StringUtils.hasText(categoryId)) {
            filters.add(Criteria.where("categoryId").is(categoryId));
        }
        if (StringUtils.hasText(brandId)) {
            filters.add(Criteria.where("brandId").is(brandId));
        }
        if (status != null) {
            filters.add(Criteria.where("status").is(status));
        }

        if (!filters.isEmpty()) {
            query.addCriteria(new Criteria().andOperator(filters.toArray(new Criteria[0])));
        }

        long total = mongoTemplate.count(query, Product.class);
        List<Product> products = mongoTemplate.find(query, Product.class);

        if (minPrice != null || maxPrice != null) {
            products = products.stream()
                    .filter(p -> matchesPriceRange(p, minPrice, maxPrice))
                    .collect(Collectors.toList());
            total = products.size();
        }

        applySort(products, sort);

        int from = Math.min((int) pageable.getOffset(), products.size());
        int to = Math.min(from + pageable.getPageSize(), products.size());
        List<ProductResponse> pageContent = products.subList(from, to).stream()
                .map(productMapper::toResponse)
                .collect(Collectors.toList());

        return new PageImpl<>(pageContent, pageable, total);
    }

    @Override
    public Page<ProductResponse> searchProducts(String q, Pageable pageable) {
        if (!StringUtils.hasText(q)) {
            return new PageImpl<>(List.of(), pageable, 0);
        }

        String regex = ".*" + q + ".*";
        Criteria searchCriteria = new Criteria().orOperator(
                Criteria.where("name").regex(regex, "i"),
                Criteria.where("shortDescription").regex(regex, "i"),
                Criteria.where("longDescription").regex(regex, "i"),
                Criteria.where("sku").regex(regex, "i")
        );

        Query query = new Query(searchCriteria);
        long total = mongoTemplate.count(query, Product.class);
        query.skip(pageable.getOffset());
        query.limit(pageable.getPageSize());

        List<ProductResponse> result = mongoTemplate.find(query, Product.class).stream()
                .map(productMapper::toResponse)
                .collect(Collectors.toList());

        return new PageImpl<>(result, pageable, total);
    }

    @Override
    public ProductResponse getProductById(String id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
    }

    @Override
    public ProductResponse createProduct(ProductRequest productRequest) {
        try {
            Product product = productMapper.toEntity(productRequest);
            if (!StringUtils.hasText(product.getId())) {
                product.setId(new ObjectId().toHexString());
            }
            product.touchForCreate();
            Product saved = productRepository.save(product);
            publishEventSafely(() -> productEventPublisher.publishProductCreated(saved), "PRODUCT_CREATED", saved.getId());
            return productMapper.toResponse(saved);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists", ex);
        }
    }

    @Override
    public ProductResponse updateProduct(String id, ProductRequest productRequest) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));

        existing.setSku(productRequest.getSku());
        existing.setName(productRequest.getName());
        existing.setShortDescription(productRequest.getShortDescription());
        existing.setLongDescription(productRequest.getLongDescription());
        existing.setCategoryId(productRequest.getCategoryId());
        existing.setBrandId(productRequest.getBrandId());
        existing.setStatus(productRequest.getStatus());
        existing.setAttributes(productRequest.getAttributes());
        existing.setMedia(productRequest.getMedia());
        existing.setMetadata(productRequest.getMetadata());
        existing.touchForUpdate();

        try {
            Product saved = productRepository.save(existing);
            publishEventSafely(() -> productEventPublisher.publishProductUpdated(saved), "PRODUCT_UPDATED", saved.getId());
            return productMapper.toResponse(saved);
        } catch (DuplicateKeyException ex) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "SKU already exists", ex);
        }
    }

    @Override
    public void deleteProduct(String id) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Product not found"));
        productRepository.deleteById(id);
        publishEventSafely(() -> productEventPublisher.publishProductDeleted(existing), "PRODUCT_DELETED", existing.getId());
    }

    @Override
    public List<ProductResponse> getProductVersions(String id) {
        return productRepository.findById(id)
                .map(productMapper::toResponse)
                .map(List::of)
                .orElse(List.of());
    }

    private void applySort(List<Product> products, String sort) {
        String normalized = (sort == null ? "newest" : sort.trim().toLowerCase(Locale.ROOT));
        switch (normalized) {
            case "price_asc" -> products.sort(Comparator.comparing(this::minProductPrice));
            case "price_desc" -> products.sort(Comparator.comparing(this::minProductPrice).reversed());
            case "popular" -> products.sort(Comparator.comparing(Product::getUpdatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
            case "rating_desc" -> products.sort(Comparator.comparing(this::ratingValue).reversed());
            case "newest" -> products.sort(Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
            default -> products.sort(Comparator.comparing(Product::getCreatedAt, Comparator.nullsLast(Comparator.naturalOrder())).reversed());
        }
    }

    private boolean matchesPriceRange(Product product, BigDecimal minPrice, BigDecimal maxPrice) {
        BigDecimal current = minProductPrice(product);
        if (minPrice != null && current.compareTo(minPrice) < 0) {
            return false;
        }
        return maxPrice == null || current.compareTo(maxPrice) <= 0;
    }

    private BigDecimal minProductPrice(Product product) {
        List<ProductPrice> prices = product.getPrices();
        if (prices == null || prices.isEmpty()) {
            return BigDecimal.ZERO;
        }
        return prices.stream()
                .map(ProductPrice::getPrice)
                .filter(java.util.Objects::nonNull)
                .min(BigDecimal::compareTo)
                .orElse(BigDecimal.ZERO);
    }

    private BigDecimal ratingValue(Product product) {
        if (product.getMetadata() == null) {
            return BigDecimal.ZERO;
        }
        Object rawRating = product.getMetadata().get("rating");
        if (rawRating == null) {
            return BigDecimal.ZERO;
        }
        try {
            return new BigDecimal(String.valueOf(rawRating));
        } catch (NumberFormatException ex) {
            return BigDecimal.ZERO;
        }
    }

    private void publishEventSafely(Runnable publishAction, String eventType, String productId) {
        if (productEventPublisher == null) {
            return;
        }
        try {
            publishAction.run();
        } catch (Exception ex) {
            log.warn("Failed to publish {} event for productId={}: {}", eventType, productId, ex.getMessage());
        }
    }
}
