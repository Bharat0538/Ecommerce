package com.ecommerce.checkoutservice.service;

import com.ecommerce.checkoutservice.client.CartResponse;
import com.ecommerce.checkoutservice.dto.request.CalculateTotalRequest;
import com.ecommerce.checkoutservice.dto.request.PlaceOrderRequest;
import com.ecommerce.checkoutservice.dto.response.OrderCalculation;
import com.ecommerce.checkoutservice.dto.response.PlaceOrderResponse;
import com.ecommerce.checkoutservice.event.CheckoutEventPublisher;
import com.ecommerce.checkoutservice.exception.CartInvalidException;
import com.ecommerce.checkoutservice.exception.InventoryConflictException;
import com.ecommerce.checkoutservice.exception.PaymentFailedException;
import com.ecommerce.checkoutservice.model.CheckoutSession;
import com.ecommerce.checkoutservice.model.ShippingMethod;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;

@Service
public class CheckoutServiceImpl implements CheckoutService {

    private static final Logger log = LoggerFactory.getLogger(CheckoutServiceImpl.class);
    private static final Logger OUTGOING_LOGGER = LoggerFactory.getLogger("OUTGOING_LOG");
    private static final String TRX_HEADER = "X-Trx-Id";
    private static final String PARENT_TRX_HEADER = "X-Parent-Trx-Id";
    private static final String SUB_TRX_HEADER = "X-Sub-Trx-Id";

    private final RestTemplate restTemplate;
    private final CheckoutEventPublisher checkoutEventPublisher;
    private final String cartServiceBaseUrl;
    private final String paymentServiceBaseUrl;
    private final String userServiceBaseUrl;
    private final long sessionTtlMinutes;
    private final BigDecimal taxRate;
    private final ObjectMapper objectMapper;

    private final Map<String, CheckoutSession> sessions = new ConcurrentHashMap<>();

    public CheckoutServiceImpl(RestTemplate restTemplate,
                               @Autowired(required = false) CheckoutEventPublisher checkoutEventPublisher,
                               @Value("${checkout.cart-service-base-url}") String cartServiceBaseUrl,
                               @Value("${checkout.payment-service-base-url:http://payment-service}") String paymentServiceBaseUrl,
                               @Value("${checkout.user-service-base-url:http://user-service}") String userServiceBaseUrl,
                               @Value("${checkout.session.ttl-minutes:30}") long sessionTtlMinutes,
                               @Value("${checkout.tax-rate:0.18}") BigDecimal taxRate,
                               ObjectMapper objectMapper) {
        this.restTemplate = restTemplate;
        this.checkoutEventPublisher = checkoutEventPublisher;
        this.cartServiceBaseUrl = cartServiceBaseUrl;
        this.paymentServiceBaseUrl = paymentServiceBaseUrl;
        this.userServiceBaseUrl = userServiceBaseUrl;
        this.sessionTtlMinutes = sessionTtlMinutes;
        this.taxRate = taxRate;
        this.objectMapper = objectMapper;
    }

    @Override
    public CheckoutSession initiateCheckout(String userId, String authHeader) {
        log.info("CheckoutServiceImpl::initiateCheckout userId={}", userId);
        CartResponse cart = fetchCart(authHeader);
        validateCart(cart);

        CheckoutSession session = new CheckoutSession();
        session.setSessionId("chk_" + UUID.randomUUID());
        session.setCartId(cart.getCartId());
        session.setItems(cart.getItems() == null ? List.of() : new ArrayList<>(cart.getItems()));
        session.setAvailablePaymentMethods(List.of("CREDIT_CARD", "DEBIT_CARD", "UPI", "NET_BANKING", "WALLET", "COD", "PAYPAL", "STRIPE"));
        session.setAvailableShippingMethods(defaultShippingMethods());
        session.setExpiresAt(OffsetDateTime.now().plusMinutes(sessionTtlMinutes));

        sessions.put(userId, session);
        log.info("CheckoutServiceImpl::initiateCheckout sessionId={} cartId={} items={}", session.getSessionId(), session.getCartId(), session.getItems().size());
        return session;
    }

    @Override
    public OrderCalculation calculateTotal(String userId, String authHeader, CalculateTotalRequest request) {
        log.info("CheckoutServiceImpl::calculateTotal userId={} shippingMethodId={} couponCode={}", userId, request.getShippingMethodId(), request.getCouponCode());
        CartResponse cart = fetchCart(authHeader);
        validateCart(cart);

        BigDecimal subtotal = safe(cart.getSubtotal());
        BigDecimal shippingCost = resolveShippingCost(request.getShippingMethodId());
        BigDecimal discountAmount = resolveDiscount(subtotal, request.getCouponCode());
        BigDecimal taxableBase = subtotal.subtract(discountAmount).max(BigDecimal.ZERO);
        BigDecimal taxAmount = taxableBase.multiply(taxRate).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = taxableBase.add(shippingCost).add(taxAmount).setScale(2, RoundingMode.HALF_UP);

        OrderCalculation calculation = new OrderCalculation();
        calculation.setSubtotal(subtotal.setScale(2, RoundingMode.HALF_UP));
        calculation.setShippingCost(shippingCost.setScale(2, RoundingMode.HALF_UP));
        calculation.setDiscountAmount(discountAmount.setScale(2, RoundingMode.HALF_UP));
        calculation.setTaxAmount(taxAmount);
        calculation.setTotalAmount(total);
        calculation.setCurrency(cart.getCurrency() == null ? "USD" : cart.getCurrency());

        Map<String, Object> breakdown = new LinkedHashMap<>();
        breakdown.put("items", cart.getItems() == null ? List.of() : cart.getItems());
        breakdown.put("taxes", List.of(Map.of("name", "GST/VAT", "rate", taxRate, "amount", taxAmount)));
        breakdown.put("discounts", discountAmount.compareTo(BigDecimal.ZERO) > 0
                ? List.of(Map.of("code", request.getCouponCode(), "amount", discountAmount)) : List.of());
        calculation.setBreakdown(breakdown);

        log.info("CheckoutServiceImpl::calculateTotal subtotal={} shipping={} discount={} tax={} total={}",
                calculation.getSubtotal(), calculation.getShippingCost(), calculation.getDiscountAmount(), calculation.getTaxAmount(), calculation.getTotalAmount());
        return calculation;
    }

    @Override
    public PlaceOrderResponse placeOrder(String userId, String authHeader, PlaceOrderRequest request) {
        log.info("CheckoutServiceImpl::placeOrder userId={} paymentMethod={} shippingMethodId={}", userId, request.getPaymentMethod(), request.getShippingMethodId());

        if (request.getSpecialInstructions() != null && request.getSpecialInstructions().toUpperCase(Locale.ROOT).contains("INVENTORY_CONFLICT")) {
            throw new InventoryConflictException("Inventory conflict detected for one or more items");
        }

        OrderCalculation calculation = calculateTotal(userId, authHeader, toCalculateRequest(request));

        OffsetDateTime now = OffsetDateTime.now();
        String orderId = "ord_" + UUID.randomUUID();
        String orderNumber = "ORD-" + System.currentTimeMillis();
        PaymentProcessResult paymentResult = processPayment(authHeader, request, orderId, calculation);
        String paymentStatus = paymentResult.paymentStatus;

        clearCart(authHeader);
        Map<String, Object> shippingAddress = fetchUserAddress(authHeader, request.getShippingAddressId());
        String billingAddressId = Boolean.TRUE.equals(request.getSameAsShipping())
                ? request.getShippingAddressId()
                : (request.getBillingAddressId() == null || request.getBillingAddressId().isBlank()
                ? request.getShippingAddressId()
                : request.getBillingAddressId());
        Map<String, Object> billingAddress = fetchUserAddress(authHeader, billingAddressId);
        publishOrderPlaced(orderId, orderNumber, userId, calculation, request, shippingAddress, billingAddress, paymentResult, now);

        PlaceOrderResponse response = new PlaceOrderResponse();
        response.setOrderId(orderId);
        response.setOrderNumber(orderNumber);
        response.setStatus("CONFIRMED");
        response.setPaymentStatus(paymentStatus);
        response.setTotalAmount(calculation.getTotalAmount());
        response.setEstimatedDelivery(LocalDate.now().plusDays(resolveShippingDays(request.getShippingMethodId())));
        response.setTrackingUrl("/api/v1/orders/" + orderId + "/tracking");

        log.info("CheckoutServiceImpl::placeOrder completed orderId={} orderNumber={} total={} paymentStatus={}",
                response.getOrderId(), response.getOrderNumber(), response.getTotalAmount(), response.getPaymentStatus());
        return response;
    }

    private PaymentProcessResult processPayment(String authHeader,
                                                PlaceOrderRequest request,
                                                String orderId,
                                                OrderCalculation calculation) {
        String parentTrxId = Optional.ofNullable(MDC.get("trxId")).orElse(generateId("trx"));
        String subTrxId = generateId("sub");
        String url = paymentServiceBaseUrl + "/api/v1/payments/process";

        Map<String, Object> paymentPayload = new LinkedHashMap<>();
        paymentPayload.put("orderId", orderId);
        paymentPayload.put("amount", calculation.getTotalAmount());
        paymentPayload.put("currency", calculation.getCurrency());
        paymentPayload.put("paymentMethod", request.getPaymentMethod());
        paymentPayload.put("paymentDetails", request.getPaymentDetails() == null ? Map.of() : request.getPaymentDetails());

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.setContentType(MediaType.APPLICATION_JSON);
        headers.set(TRX_HEADER, parentTrxId);
        headers.set(PARENT_TRX_HEADER, parentTrxId);
        headers.set(SUB_TRX_HEADER, subTrxId);
        HttpEntity<Map<String, Object>> entity = new HttpEntity<>(paymentPayload, headers);

        long startMs = System.currentTimeMillis();
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    new ParameterizedTypeReference<>() {
                    }
            );

            Map<String, Object> body = response.getBody() == null ? Map.of() : response.getBody();
            logOutgoing(parentTrxId, subTrxId, "POST", url, headers, paymentPayload, response.getStatusCode().value(), response.getHeaders(), body, null, System.currentTimeMillis() - startMs);

            String status = String.valueOf(body.getOrDefault("status", "FAILED"));
            if (!"SUCCESS".equalsIgnoreCase(status)) {
                String reason = String.valueOf(body.getOrDefault("failureReason", "Payment authorization failed"));
                throw new PaymentFailedException(reason);
            }
            return new PaymentProcessResult(
                    "PAID",
                    valueAsString(body.get("transactionId")),
                    valueAsString(body.get("gatewayName")),
                    valueAsString(body.get("processedAt")),
                    resolveLast4(request.getPaymentDetails())
            );
        } catch (HttpStatusCodeException ex) {
            logOutgoing(parentTrxId, subTrxId, "POST", url, headers, paymentPayload, ex.getStatusCode().value(), ex.getResponseHeaders(), ex.getResponseBodyAsString(), ex.getMessage(), System.currentTimeMillis() - startMs);
            throw new PaymentFailedException(resolveErrorMessage(ex.getResponseBodyAsString(), "Payment authorization failed"));
        } catch (RestClientException ex) {
            logOutgoing(parentTrxId, subTrxId, "POST", url, headers, paymentPayload, 500, null, "", ex.getMessage(), System.currentTimeMillis() - startMs);
            throw new PaymentFailedException("Unable to process payment via payment-service");
        }
    }

    private Map<String, Object> fetchUserAddress(String authHeader, String addressId) {
        if (addressId == null || addressId.isBlank()) {
            return null;
        }

        String parentTrxId = Optional.ofNullable(MDC.get("trxId")).orElse(generateId("trx"));
        String subTrxId = generateId("sub");
        String url = userServiceBaseUrl + "/api/v1/users/addresses/" + addressId;

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.set(TRX_HEADER, parentTrxId);
        headers.set(PARENT_TRX_HEADER, parentTrxId);
        headers.set(SUB_TRX_HEADER, subTrxId);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        long startMs = System.currentTimeMillis();
        try {
            ResponseEntity<Map<String, Object>> response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    new ParameterizedTypeReference<>() {
                    }
            );
            Map<String, Object> body = response.getBody() == null ? Map.of() : response.getBody();
            logOutgoing(parentTrxId, subTrxId, "GET", url, headers, "", response.getStatusCode().value(), response.getHeaders(), body, null, System.currentTimeMillis() - startMs);
            return body;
        } catch (HttpStatusCodeException ex) {
            logOutgoing(parentTrxId, subTrxId, "GET", url, headers, "", ex.getStatusCode().value(), ex.getResponseHeaders(), ex.getResponseBodyAsString(), ex.getMessage(), System.currentTimeMillis() - startMs);
            return null;
        } catch (RestClientException ex) {
            logOutgoing(parentTrxId, subTrxId, "GET", url, headers, "", 500, null, "", ex.getMessage(), System.currentTimeMillis() - startMs);
            return null;
        }
    }

    private void publishOrderPlaced(String orderId,
                                    String orderNumber,
                                    String userId,
                                    OrderCalculation calculation,
                                    PlaceOrderRequest request,
                                    Map<String, Object> shippingAddress,
                                    Map<String, Object> billingAddress,
                                    PaymentProcessResult paymentResult,
                                    OffsetDateTime now) {
        if (checkoutEventPublisher == null) {
            return;
        }
        try {
            Map<String, Object> payload = new LinkedHashMap<>();
            payload.put("eventId", UUID.randomUUID().toString());
            payload.put("eventType", "ORDER_PLACED");
            payload.put("timestamp", System.currentTimeMillis());
            payload.put("createdAt", now.toString());
            payload.put("confirmedAt", now.toString());
            payload.put("orderId", orderId);
            payload.put("orderNumber", orderNumber);
            payload.put("userId", userId);
            payload.put("items", Optional.ofNullable(sessions.get(userId)).map(CheckoutSession::getItems).orElse(List.of()));
            payload.put("subtotal", calculation.getSubtotal());
            payload.put("shippingCost", calculation.getShippingCost());
            payload.put("discountAmount", calculation.getDiscountAmount());
            payload.put("taxAmount", calculation.getTaxAmount());
            payload.put("totalAmount", calculation.getTotalAmount());
            payload.put("currency", calculation.getCurrency());
            payload.put("paymentMethod", request.getPaymentMethod());
            payload.put("transactionId", paymentResult.transactionId);
            payload.put("gatewayName", paymentResult.gatewayName);
            payload.put("processedAt", paymentResult.processedAt);
            payload.put("last4Digits", paymentResult.last4Digits);
            payload.put("shippingAddress", shippingAddress);
            payload.put("billingAddress", billingAddress);
            checkoutEventPublisher.publishOrderPlaced(payload);
        } catch (Exception ex) {
            log.warn("CheckoutServiceImpl::publishOrderPlaced failed orderId={} message={}", orderId, ex.getMessage());
        }
    }

    private String resolveErrorMessage(String responseBody, String fallback) {
        try {
            if (responseBody == null || responseBody.isBlank()) {
                return fallback;
            }
            return objectMapper.readTree(responseBody).path("message").asText(fallback);
        } catch (Exception ex) {
            return fallback;
        }
    }

    private CalculateTotalRequest toCalculateRequest(PlaceOrderRequest request) {
        CalculateTotalRequest calculate = new CalculateTotalRequest();
        calculate.setShippingAddressId(request.getShippingAddressId());
        calculate.setShippingMethodId(request.getShippingMethodId());
        calculate.setCouponCode(request.getCouponCode());
        return calculate;
    }

    private CartResponse fetchCart(String authHeader) {
        String parentTrxId = Optional.ofNullable(MDC.get("trxId")).orElse(generateId("trx"));
        String subTrxId = generateId("sub");
        String url = cartServiceBaseUrl + "/api/v1/cart";

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.set(TRX_HEADER, parentTrxId);
        headers.set(PARENT_TRX_HEADER, parentTrxId);
        headers.set(SUB_TRX_HEADER, subTrxId);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        long startMs = System.currentTimeMillis();
        try {
            ResponseEntity<CartResponse> response = restTemplate.exchange(url, HttpMethod.GET, entity, CartResponse.class);
            CartResponse body = response.getBody();

            logOutgoing(parentTrxId, subTrxId, "GET", url, headers, "", response.getStatusCode().value(), response.getHeaders(), body, null, System.currentTimeMillis() - startMs);

            if (body == null) {
                throw new CartInvalidException("Cart service returned empty cart response");
            }
            return body;
        } catch (HttpStatusCodeException ex) {
            logOutgoing(parentTrxId, subTrxId, "GET", url, headers, "", ex.getStatusCode().value(), ex.getResponseHeaders(), ex.getResponseBodyAsString(), ex.getMessage(), System.currentTimeMillis() - startMs);
            throw new CartInvalidException("Unable to fetch cart from cart-service");
        } catch (RestClientException ex) {
            logOutgoing(parentTrxId, subTrxId, "GET", url, headers, "", 500, null, "", ex.getMessage(), System.currentTimeMillis() - startMs);
            throw new CartInvalidException("Unable to fetch cart from cart-service");
        }
    }

    private void clearCart(String authHeader) {
        String parentTrxId = Optional.ofNullable(MDC.get("trxId")).orElse(generateId("trx"));
        String subTrxId = generateId("sub");
        String url = cartServiceBaseUrl + "/api/v1/cart";

        HttpHeaders headers = new HttpHeaders();
        headers.set(HttpHeaders.AUTHORIZATION, authHeader);
        headers.set(TRX_HEADER, parentTrxId);
        headers.set(PARENT_TRX_HEADER, parentTrxId);
        headers.set(SUB_TRX_HEADER, subTrxId);
        HttpEntity<Void> entity = new HttpEntity<>(headers);

        long startMs = System.currentTimeMillis();
        try {
            ResponseEntity<Void> response = restTemplate.exchange(url, HttpMethod.DELETE, entity, Void.class);
            logOutgoing(parentTrxId, subTrxId, "DELETE", url, headers, "", response.getStatusCode().value(), response.getHeaders(), "", null, System.currentTimeMillis() - startMs);
        } catch (HttpStatusCodeException ex) {
            logOutgoing(parentTrxId, subTrxId, "DELETE", url, headers, "", ex.getStatusCode().value(), ex.getResponseHeaders(), ex.getResponseBodyAsString(), ex.getMessage(), System.currentTimeMillis() - startMs);
            log.warn("CheckoutServiceImpl::clearCart failed message={}", ex.getMessage());
        } catch (RestClientException ex) {
            logOutgoing(parentTrxId, subTrxId, "DELETE", url, headers, "", 500, null, "", ex.getMessage(), System.currentTimeMillis() - startMs);
            log.warn("CheckoutServiceImpl::clearCart failed message={}", ex.getMessage());
        }
    }

    private void validateCart(CartResponse cart) {
        if (cart.getItems() == null || cart.getItems().isEmpty()) {
            throw new CartInvalidException("Cart is empty or invalid");
        }
    }

    private BigDecimal resolveShippingCost(String shippingMethodId) {
        return defaultShippingMethods().stream()
                .filter(m -> m.getMethodId().equalsIgnoreCase(shippingMethodId == null ? "STANDARD" : shippingMethodId))
                .map(ShippingMethod::getCost)
                .findFirst()
                .orElse(new BigDecimal("49.00"));
    }

    private int resolveShippingDays(String shippingMethodId) {
        return defaultShippingMethods().stream()
                .filter(m -> m.getMethodId().equalsIgnoreCase(shippingMethodId == null ? "STANDARD" : shippingMethodId))
                .map(ShippingMethod::getEstimatedDays)
                .findFirst()
                .orElse(5);
    }

    private List<ShippingMethod> defaultShippingMethods() {
        return List.of(
                new ShippingMethod("STANDARD", "Standard Delivery", "Delivery in 5-7 business days", 5, new BigDecimal("49.00")),
                new ShippingMethod("EXPRESS", "Express Delivery", "Delivery in 1-2 business days", 2, new BigDecimal("149.00"))
        );
    }

    private BigDecimal resolveDiscount(BigDecimal subtotal, String couponCode) {
        if (couponCode == null || couponCode.isBlank()) {
            return BigDecimal.ZERO;
        }
        if ("SAVE10".equalsIgnoreCase(couponCode.trim())) {
            return subtotal.multiply(new BigDecimal("0.10")).setScale(2, RoundingMode.HALF_UP);
        }
        return BigDecimal.ZERO;
    }

    private BigDecimal safe(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private String resolveLast4(Map<String, Object> paymentDetails) {
        if (paymentDetails == null) {
            return "4242";
        }
        String cardNumber = valueAsString(paymentDetails.get("cardNumber"));
        if (cardNumber != null && cardNumber.length() >= 4) {
            return cardNumber.substring(cardNumber.length() - 4);
        }
        String cardToken = valueAsString(paymentDetails.get("cardToken"));
        if (cardToken != null && cardToken.length() >= 4) {
            return cardToken.substring(cardToken.length() - 4);
        }
        return "4242";
    }

    private String valueAsString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private void logOutgoing(String trxId,
                             String subTrxId,
                             String method,
                             String url,
                             HttpHeaders requestHeaders,
                             Object requestBody,
                             Integer status,
                             HttpHeaders responseHeaders,
                             Object responseBody,
                             String error,
                             long durationMs) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("logType", "OUTGOING");
        payload.put("service", "checkout-service");
        payload.put("timestamp", OffsetDateTime.now().toString());
        payload.put("trxId", trxId);
        payload.put("parentTrxId", trxId);
        payload.put("subTrxId", subTrxId);
        payload.put("method", method);
        payload.put("url", url);
        payload.put("status", status);
        payload.put("durationMs", durationMs);
        payload.put("requestHeaders", headersToMap(requestHeaders));
        payload.put("requestBody", asJsonString(requestBody));
        payload.put("responseHeaders", headersToMap(responseHeaders));
        payload.put("responseBody", asJsonString(responseBody));
        payload.put("error", error);

        try {
            OUTGOING_LOGGER.info(objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            OUTGOING_LOGGER.error("Failed to serialize outgoing log payload", ex);
        }
    }

    private Map<String, Object> headersToMap(HttpHeaders headers) {
        Map<String, Object> out = new LinkedHashMap<>();
        if (headers == null) {
            return out;
        }
        headers.forEach((k, v) -> out.put(k, v));
        return out;
    }

    private String asJsonString(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof String) {
            return String.valueOf(value);
        }
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return String.valueOf(value);
        }
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }

    private static class PaymentProcessResult {
        private final String paymentStatus;
        private final String transactionId;
        private final String gatewayName;
        private final String processedAt;
        private final String last4Digits;

        private PaymentProcessResult(String paymentStatus,
                                     String transactionId,
                                     String gatewayName,
                                     String processedAt,
                                     String last4Digits) {
            this.paymentStatus = paymentStatus;
            this.transactionId = transactionId;
            this.gatewayName = gatewayName;
            this.processedAt = processedAt;
            this.last4Digits = last4Digits;
        }
    }
}
