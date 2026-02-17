package com.ecommerce.orderservice.event;

import com.ecommerce.orderservice.model.Address;
import com.ecommerce.orderservice.model.OrderDetail;
import com.ecommerce.orderservice.model.OrderItem;
import com.ecommerce.orderservice.model.OrderStatus;
import com.ecommerce.orderservice.model.PaymentDetails;
import com.ecommerce.orderservice.model.PaymentStatus;
import com.ecommerce.orderservice.model.StatusHistory;
import com.ecommerce.orderservice.store.OrderStore;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;

@Component
@ConditionalOnProperty(name = "app.events.kafka.enabled", havingValue = "true")
public class OrderPlacedEventConsumer {

    private static final Logger log = LoggerFactory.getLogger(OrderPlacedEventConsumer.class);

    private final ObjectMapper objectMapper;
    private final OrderStore orderStore;

    public OrderPlacedEventConsumer(ObjectMapper objectMapper, OrderStore orderStore) {
        this.objectMapper = objectMapper;
        this.orderStore = orderStore;
    }

    @KafkaListener(topics = "order-placed", groupId = "order-service")
    public void handleOrderPlaced(String message) {
        Map<String, Object> event;
        try {
            event = objectMapper.readValue(message, new TypeReference<>() {});
        } catch (Exception ex) {
            log.warn("ASYNC_INCOMING_FAILED service=order-service topic=order-placed reason=unparseable-json message={}", ex.getMessage());
            return;
        }

        String trxId = valueAsString(event.get("trxId"));
        if (trxId == null || trxId.isBlank()) {
            trxId = generateId("trx");
        }
        String subTrxId = generateId("sub");

        MDC.put("trxId", trxId);
        MDC.put("parentTrxId", valueAsString(event.get("parentTrxId")));
        MDC.put("subTrxId", subTrxId);

        try {
            String orderId = valueAsString(event.get("orderId"));
            String userId = valueAsString(event.get("userId"));
            if (orderId == null || orderId.isBlank() || userId == null || userId.isBlank()) {
                log.warn("ASYNC_INCOMING_FAILED service=order-service topic=order-placed trxId={} subTrxId={} reason=missing-orderId-or-userId",
                        trxId, subTrxId);
                return;
            }

            if (orderStore.findByUserIdAndOrderId(userId, orderId).isPresent()) {
                log.info("ASYNC_INCOMING_DUPLICATE service=order-service topic=order-placed trxId={} subTrxId={} orderId={} userId={}",
                        trxId, subTrxId, orderId, userId);
                return;
            }

            OrderDetail order = new OrderDetail();
            OffsetDateTime createdAt = parseOffsetDateTime(event.get("createdAt"));
            if (createdAt == null) {
                createdAt = OffsetDateTime.now();
            }

            order.setUserId(userId);
            order.setOrderId(orderId);
            order.setOrderNumber(nonBlank(valueAsString(event.get("orderNumber")), "ORD-" + System.currentTimeMillis()));
            order.setStatus(OrderStatus.CONFIRMED);
            order.setPaymentStatus(PaymentStatus.PAID);

            BigDecimal totalAmount = toBigDecimal(event.get("totalAmount"));
            if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
                totalAmount = toBigDecimal(event.get("amount"));
            }
            if (totalAmount.compareTo(BigDecimal.ZERO) <= 0) {
                totalAmount = BigDecimal.ZERO;
            }

            BigDecimal subtotal = toBigDecimal(event.get("subtotal"));
            if (subtotal.compareTo(BigDecimal.ZERO) <= 0) {
                subtotal = totalAmount;
            }
            order.setSubtotal(subtotal);
            order.setTaxAmount(toBigDecimal(event.get("taxAmount")));
            order.setShippingCost(toBigDecimal(event.get("shippingCost")));
            order.setDiscountAmount(toBigDecimal(event.get("discountAmount")));
            order.setTotalAmount(totalAmount);
            order.setCurrency(nonBlank(valueAsString(event.get("currency")), "USD"));
            order.setCreatedAt(createdAt);
            order.setConfirmedAt(parseOffsetDateTime(event.get("confirmedAt")) == null ? createdAt : parseOffsetDateTime(event.get("confirmedAt")));
            order.setEstimatedDelivery(LocalDate.now().plusDays(5));

            order.setItems(parseItems(event.get("items")));
            order.setShippingAddress(parseAddress(event.get("shippingAddress")));
            order.setBillingAddress(parseAddress(event.get("billingAddress")));

            PaymentDetails paymentDetails = new PaymentDetails();
            paymentDetails.setPaymentMethod(nonBlank(valueAsString(event.get("paymentMethod")), "CREDIT_CARD"));
            paymentDetails.setLast4Digits(nonBlank(valueAsString(event.get("last4Digits")), "4242"));
            paymentDetails.setTransactionId(nonBlank(valueAsString(event.get("transactionId")), "txn-" + UUID.randomUUID()));
            paymentDetails.setGatewayName(nonBlank(valueAsString(event.get("gatewayName")), "Stripe"));
            paymentDetails.setProcessedAt(parseOffsetDateTime(event.get("processedAt")) == null ? order.getConfirmedAt() : parseOffsetDateTime(event.get("processedAt")));
            order.setPaymentDetails(paymentDetails);

            List<StatusHistory> history = new ArrayList<>();
            history.add(new StatusHistory("ORDER_CREATED", order.getCreatedAt(), "Order created from order-placed event"));
            history.add(new StatusHistory("ORDER_CONFIRMED", order.getConfirmedAt(), "Payment marked as paid"));
            order.setStatusHistory(history);

            orderStore.save(order);

            log.info("ASYNC_INCOMING_SUCCESS service=order-service topic=order-placed trxId={} subTrxId={} orderId={} userId={}",
                    trxId, subTrxId, orderId, userId);
        } catch (Exception ex) {
            log.warn("ASYNC_INCOMING_FAILED service=order-service topic=order-placed trxId={} subTrxId={} reason={}",
                    trxId, subTrxId, ex.getMessage());
        } finally {
            MDC.remove("trxId");
            MDC.remove("parentTrxId");
            MDC.remove("subTrxId");
        }
    }

    private List<OrderItem> parseItems(Object rawItems) {
        if (!(rawItems instanceof List<?> rawList) || rawList.isEmpty()) {
            return List.of();
        }

        List<OrderItem> items = new ArrayList<>();
        for (Object raw : rawList) {
            if (!(raw instanceof Map<?, ?> map)) {
                continue;
            }
            OrderItem item = new OrderItem();
            item.setOrderItemId(nonBlank(valueAsString(map.get("itemId")), "item-" + UUID.randomUUID()));
            item.setProductId(valueAsString(map.get("productId")));
            item.setSku(valueAsString(map.get("sku")));
            item.setProductName(valueAsString(map.get("productName")));
            item.setProductImage(valueAsString(map.get("productImage")));
            item.setQuantity(toInteger(map.get("quantity"), 1));
            item.setUnitPrice(toBigDecimal(map.get("unitPrice")));
            item.setTotalPrice(toBigDecimal(map.get("lineTotal")));
            item.setTaxAmount(toBigDecimal(map.get("taxAmount")));
            item.setDiscountAmount(toBigDecimal(map.get("discountAmount")));
            items.add(item);
        }
        return items;
    }

    private Address parseAddress(Object rawAddress) {
        if (!(rawAddress instanceof Map<?, ?> map)) {
            return null;
        }
        return new Address(
                valueAsString(map.get("fullName")),
                valueAsString(map.get("phoneNumber")),
                valueAsString(map.get("addressLine1")),
                valueAsString(map.get("addressLine2")),
                valueAsString(map.get("city")),
                valueAsString(map.get("state")),
                valueAsString(map.get("postalCode")),
                valueAsString(map.get("country"))
        );
    }

    private OffsetDateTime parseOffsetDateTime(Object value) {
        String raw = valueAsString(value);
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return OffsetDateTime.parse(raw);
        } catch (DateTimeParseException ex) {
            return null;
        }
    }

    private int toInteger(Object value, int defaultValue) {
        if (value instanceof Number num) {
            return num.intValue();
        }
        try {
            return Integer.parseInt(valueAsString(value));
        } catch (Exception ex) {
            return defaultValue;
        }
    }

    private BigDecimal toBigDecimal(Object value) {
        if (value == null) {
            return BigDecimal.ZERO;
        }
        if (value instanceof BigDecimal bd) {
            return bd;
        }
        if (value instanceof Number num) {
            return BigDecimal.valueOf(num.doubleValue());
        }
        try {
            return new BigDecimal(value.toString());
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private String valueAsString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private String nonBlank(String value, String defaultValue) {
        return value == null || value.isBlank() ? defaultValue : value;
    }

    private String generateId(String prefix) {
        return prefix + "-" + System.currentTimeMillis() + "-" + ThreadLocalRandom.current().nextInt(100000);
    }
}
