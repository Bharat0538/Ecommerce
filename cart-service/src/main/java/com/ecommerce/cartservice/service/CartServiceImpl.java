package com.ecommerce.cartservice.service;

import com.ecommerce.cartservice.dto.request.AddCartItemRequest;
import com.ecommerce.cartservice.dto.request.UpdateCartItemRequest;
import com.ecommerce.cartservice.dto.response.CartValidationResponse;
import com.ecommerce.cartservice.event.CartEventPublisher;
import com.ecommerce.cartservice.exception.CartItemNotFoundException;
import com.ecommerce.cartservice.exception.CartNotFoundException;
import com.ecommerce.cartservice.model.Cart;
import com.ecommerce.cartservice.model.CartItem;
import com.ecommerce.cartservice.store.CartStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class CartServiceImpl implements CartService {

    private static final Logger log = LoggerFactory.getLogger(CartServiceImpl.class);

    private final CartStore cartStore;
    private final CartEventPublisher cartEventPublisher;

    public CartServiceImpl(CartStore cartStore,
                           @Autowired(required = false) CartEventPublisher cartEventPublisher) {
        this.cartStore = cartStore;
        this.cartEventPublisher = cartEventPublisher;
    }

    @Override
    public Cart getCart(String userId) {
        log.info("CartServiceImpl::getCart userId={}", userId);
        return cartStore.findByUserId(userId)
                .map(cart -> {
                    cart.ensureInitialized(userId);
                    recalculate(cart);
                    Cart saved = cartStore.save(userId, cart);
                    log.info("CartServiceImpl::getCart cartId={} totalItems={} subtotal={}", saved.getCartId(), saved.getTotalItems(), saved.getSubtotal());
                    return saved;
                })
                .orElseThrow(() -> new CartNotFoundException(userId));
    }

    @Override
    public void clearCart(String userId) {
        log.info("CartServiceImpl::clearCart userId={}", userId);
        cartStore.deleteByUserId(userId);
    }

    @Override
    public Cart addItem(String userId, AddCartItemRequest request) {
        log.info("CartServiceImpl::addItem userId={} productId={} quantity={} sku={}", userId, request.getProductId(), request.getQuantity(), request.getSku());

        Cart cart = cartStore.findByUserId(userId).orElseGet(Cart::new);
        cart.ensureInitialized(userId);

        CartItem existing = cart.getItems().stream()
                .filter(i -> request.getProductId().equals(i.getProductId()))
                .findFirst()
                .orElse(null);

        CartItem target;
        if (existing != null) {
            existing.setQuantity(existing.getQuantity() + request.getQuantity());
            existing.setUnitPrice(request.getUnitPrice());
            existing.setProductName(request.getProductName());
            existing.setSku(request.getSku());
            target = existing;
            log.info("CartServiceImpl::addItem mergedExisting itemId={} newQuantity={}", target.getItemId(), target.getQuantity());
        } else {
            CartItem item = new CartItem();
            item.setItemId(UUID.randomUUID().toString());
            item.setProductId(request.getProductId());
            item.setSku(request.getSku());
            item.setProductName(request.getProductName());
            item.setQuantity(request.getQuantity());
            item.setUnitPrice(request.getUnitPrice());
            cart.getItems().add(item);
            target = item;
            log.info("CartServiceImpl::addItem created itemId={}", target.getItemId());
        }

        if (request.getCurrency() != null && !request.getCurrency().isBlank()) {
            cart.setCurrency(request.getCurrency());
        }

        recalculate(cart);
        Cart saved = cartStore.save(userId, cart);
        publishSafely(saved, "ADD_ITEM", target);
        log.info("CartServiceImpl::addItem completed cartId={} totalItems={} subtotal={}", saved.getCartId(), saved.getTotalItems(), saved.getSubtotal());
        return saved;
    }

    @Override
    public Cart updateItem(String userId, String itemId, UpdateCartItemRequest request) {
        log.info("CartServiceImpl::updateItem userId={} itemId={} quantity={}", userId, itemId, request.getQuantity());
        Cart cart = getCart(userId);
        CartItem item = cart.getItems().stream()
                .filter(i -> itemId.equals(i.getItemId()))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException(itemId));

        item.setQuantity(request.getQuantity());
        recalculate(cart);
        Cart saved = cartStore.save(userId, cart);
        publishSafely(saved, "UPDATE_ITEM", item);
        log.info("CartServiceImpl::updateItem completed cartId={} totalItems={} subtotal={}", saved.getCartId(), saved.getTotalItems(), saved.getSubtotal());
        return saved;
    }

    @Override
    public Cart removeItem(String userId, String itemId) {
        log.info("CartServiceImpl::removeItem userId={} itemId={}", userId, itemId);
        Cart cart = getCart(userId);
        CartItem item = cart.getItems().stream()
                .filter(i -> itemId.equals(i.getItemId()))
                .findFirst()
                .orElseThrow(() -> new CartItemNotFoundException(itemId));

        cart.getItems().removeIf(i -> itemId.equals(i.getItemId()));
        recalculate(cart);
        Cart saved = cartStore.save(userId, cart);
        publishSafely(saved, "REMOVE_ITEM", item);
        log.info("CartServiceImpl::removeItem completed cartId={} totalItems={} subtotal={}", saved.getCartId(), saved.getTotalItems(), saved.getSubtotal());
        return saved;
    }

    @Override
    public CartValidationResponse validateCart(String userId) {
        log.info("CartServiceImpl::validateCart userId={}", userId);
        Cart cart = getCart(userId);
        List<String> issues = new ArrayList<>();

        if (cart.getItems().isEmpty()) {
            issues.add("Cart is empty");
        }

        cart.getItems().forEach(item -> {
            if (item.getQuantity() == null || item.getQuantity() <= 0) {
                issues.add("Invalid quantity for item: " + item.getItemId());
            }
            if (item.getUnitPrice() == null || item.getUnitPrice().compareTo(BigDecimal.ZERO) <= 0) {
                issues.add("Invalid unit price for item: " + item.getItemId());
            }
        });

        CartValidationResponse response = new CartValidationResponse(
                issues.isEmpty(),
                issues,
                cart.getTotalItems(),
                cart.getSubtotal(),
                cart.getCurrency()
        );

        log.info("CartServiceImpl::validateCart completed valid={} issuesCount={}", response.isValid(), response.getIssues() == null ? 0 : response.getIssues().size());
        return response;
    }

    private void recalculate(Cart cart) {
        BigDecimal subtotal = BigDecimal.ZERO;
        int totalQty = 0;

        for (CartItem item : cart.getItems()) {
            BigDecimal price = item.getUnitPrice() == null ? BigDecimal.ZERO : item.getUnitPrice();
            int qty = item.getQuantity() == null ? 0 : item.getQuantity();
            BigDecimal lineTotal = price.multiply(BigDecimal.valueOf(qty)).setScale(2, RoundingMode.HALF_UP);
            item.setLineTotal(lineTotal);
            subtotal = subtotal.add(lineTotal);
            totalQty += qty;
        }

        cart.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        cart.setTotalItems(totalQty);
        cart.ensureInitialized(cart.getUserId());
    }

    private void publishSafely(Cart cart, String action, CartItem item) {
        if (cartEventPublisher == null) {
            return;
        }
        try {
            cartEventPublisher.publishCartUpdated(cart, action, item);
        } catch (Exception ex) {
            log.warn("CartServiceImpl::publishSafely failed action={} cartId={} message={}", action, cart.getCartId(), ex.getMessage());
        }
    }
}
