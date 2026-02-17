package com.ecommerce.checkoutservice.service;

import com.ecommerce.checkoutservice.dto.request.CalculateTotalRequest;
import com.ecommerce.checkoutservice.dto.request.PlaceOrderRequest;
import com.ecommerce.checkoutservice.dto.response.OrderCalculation;
import com.ecommerce.checkoutservice.dto.response.PlaceOrderResponse;
import com.ecommerce.checkoutservice.model.CheckoutSession;

public interface CheckoutService {
    CheckoutSession initiateCheckout(String userId, String authHeader);
    OrderCalculation calculateTotal(String userId, String authHeader, CalculateTotalRequest request);
    PlaceOrderResponse placeOrder(String userId, String authHeader, PlaceOrderRequest request);
}
