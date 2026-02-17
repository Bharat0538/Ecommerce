package com.ecommerce.cartservice.store;

import com.ecommerce.cartservice.model.Cart;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Optional;

@Component
@ConditionalOnProperty(name = "app.cart.store", havingValue = "redis")
public class RedisCartStore implements CartStore {

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;
    private final long ttlDays;

    public RedisCartStore(StringRedisTemplate redisTemplate,
                          ObjectMapper objectMapper,
                          @Value("${app.cart.ttl-days:7}") long ttlDays) {
        this.redisTemplate = redisTemplate;
        this.objectMapper = objectMapper;
        this.ttlDays = ttlDays;
    }

    @Override
    public Optional<Cart> findByUserId(String userId) {
        String raw = redisTemplate.opsForValue().get(key(userId));
        if (raw == null || raw.isBlank()) {
            return Optional.empty();
        }
        try {
            Cart cart = objectMapper.readValue(raw, Cart.class);
            redisTemplate.expire(key(userId), Duration.ofDays(ttlDays));
            return Optional.of(cart);
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to deserialize cart", ex);
        }
    }

    @Override
    public Cart save(String userId, Cart cart) {
        try {
            redisTemplate.opsForValue().set(key(userId), objectMapper.writeValueAsString(cart), Duration.ofDays(ttlDays));
            return cart;
        } catch (Exception ex) {
            throw new IllegalStateException("Unable to serialize cart", ex);
        }
    }

    @Override
    public void deleteByUserId(String userId) {
        redisTemplate.delete(key(userId));
    }

    private String key(String userId) {
        return "cart:" + userId;
    }
}
