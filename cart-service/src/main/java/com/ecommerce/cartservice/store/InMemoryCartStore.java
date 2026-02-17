package com.ecommerce.cartservice.store;

import com.ecommerce.cartservice.model.Cart;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Component
@Primary
public class InMemoryCartStore implements CartStore {

    private final Map<String, Entry> storage = new ConcurrentHashMap<>();
    private final long ttlDays;

    public InMemoryCartStore(@Value("${app.cart.ttl-days:7}") long ttlDays) {
        this.ttlDays = ttlDays;
    }

    @Override
    public Optional<Cart> findByUserId(String userId) {
        Entry entry = storage.get(userId);
        if (entry == null) {
            return Optional.empty();
        }
        if (entry.expiresAt.isBefore(OffsetDateTime.now())) {
            storage.remove(userId);
            return Optional.empty();
        }
        entry.expiresAt = OffsetDateTime.now().plusDays(ttlDays);
        return Optional.of(entry.cart);
    }

    @Override
    public Cart save(String userId, Cart cart) {
        storage.put(userId, new Entry(cart, OffsetDateTime.now().plusDays(ttlDays)));
        return cart;
    }

    @Override
    public void deleteByUserId(String userId) {
        storage.remove(userId);
    }

    private static class Entry {
        private final Cart cart;
        private OffsetDateTime expiresAt;

        private Entry(Cart cart, OffsetDateTime expiresAt) {
            this.cart = cart;
            this.expiresAt = expiresAt;
        }
    }
}
