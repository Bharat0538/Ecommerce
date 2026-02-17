package com.ecommerce.cartservice.controller;

import com.ecommerce.cartservice.dto.request.AddCartItemRequest;
import com.ecommerce.cartservice.dto.request.UpdateCartItemRequest;
import com.ecommerce.cartservice.dto.response.CartValidationResponse;
import com.ecommerce.cartservice.model.Cart;
import com.ecommerce.cartservice.service.CartService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/cart")
public class CartController {

    private static final Logger log = LoggerFactory.getLogger(CartController.class);

    private final CartService cartService;

    public CartController(CartService cartService) {
        this.cartService = cartService;
    }

    @GetMapping
    public ResponseEntity<Cart> getCart(Authentication authentication) {
        log.info("CartController::getCart userId={}", authentication.getName());
        return ResponseEntity.ok(cartService.getCart(authentication.getName()));
    }

    @DeleteMapping
    public ResponseEntity<Void> clearCart(Authentication authentication) {
        log.info("CartController::clearCart userId={}", authentication.getName());
        cartService.clearCart(authentication.getName());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/items")
    public ResponseEntity<Cart> addItem(@Valid @RequestBody AddCartItemRequest request,
                                        Authentication authentication) {
        log.info("CartController::addItem userId={} productId={} quantity={}", authentication.getName(), request.getProductId(), request.getQuantity());
        return ResponseEntity.ok(cartService.addItem(authentication.getName(), request));
    }

    @PutMapping("/items/{itemId}")
    public ResponseEntity<Cart> updateItem(@PathVariable String itemId,
                                           @Valid @RequestBody UpdateCartItemRequest request,
                                           Authentication authentication) {
        log.info("CartController::updateItem userId={} itemId={} quantity={}", authentication.getName(), itemId, request.getQuantity());
        return ResponseEntity.ok(cartService.updateItem(authentication.getName(), itemId, request));
    }

    @DeleteMapping("/items/{itemId}")
    public ResponseEntity<Cart> removeItem(@PathVariable String itemId,
                                           Authentication authentication) {
        log.info("CartController::removeItem userId={} itemId={}", authentication.getName(), itemId);
        return ResponseEntity.ok(cartService.removeItem(authentication.getName(), itemId));
    }

    @PostMapping("/validate")
    public ResponseEntity<CartValidationResponse> validate(Authentication authentication) {
        log.info("CartController::validate userId={}", authentication.getName());
        return ResponseEntity.ok(cartService.validateCart(authentication.getName()));
    }
}
