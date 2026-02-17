package com.ecommerce.checkoutservice.controller;

import com.ecommerce.checkoutservice.dto.request.CalculateTotalRequest;
import com.ecommerce.checkoutservice.dto.request.PlaceOrderRequest;
import com.ecommerce.checkoutservice.dto.response.OrderCalculation;
import com.ecommerce.checkoutservice.dto.response.PlaceOrderResponse;
import com.ecommerce.checkoutservice.model.CheckoutSession;
import com.ecommerce.checkoutservice.service.CheckoutService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/checkout")
public class CheckoutController {

    private static final Logger log = LoggerFactory.getLogger(CheckoutController.class);
    private final CheckoutService checkoutService;

    public CheckoutController(CheckoutService checkoutService) {
        this.checkoutService = checkoutService;
    }

    @PostMapping("/initiate")
    public ResponseEntity<CheckoutSession> initiate(Authentication authentication,
                                                    @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader) {
        log.info("CheckoutController::initiate userId={}", authentication.getName());
        return ResponseEntity.ok(checkoutService.initiateCheckout(authentication.getName(), authHeader));
    }

    @PostMapping("/calculate")
    public ResponseEntity<OrderCalculation> calculate(Authentication authentication,
                                                      @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
                                                      @Valid @RequestBody CalculateTotalRequest request) {
        log.info("CheckoutController::calculate userId={} shippingMethodId={} couponCode={}", authentication.getName(), request.getShippingMethodId(), request.getCouponCode());
        return ResponseEntity.ok(checkoutService.calculateTotal(authentication.getName(), authHeader, request));
    }

    @PostMapping("/place-order")
    public ResponseEntity<PlaceOrderResponse> placeOrder(Authentication authentication,
                                                         @RequestHeader(HttpHeaders.AUTHORIZATION) String authHeader,
                                                         @Valid @RequestBody PlaceOrderRequest request) {
        log.info("CheckoutController::placeOrder userId={} paymentMethod={}", authentication.getName(), request.getPaymentMethod());
        return ResponseEntity.status(HttpStatus.CREATED).body(checkoutService.placeOrder(authentication.getName(), authHeader, request));
    }
}
