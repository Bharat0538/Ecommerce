package com.ecommerce.orderservice.service;

import com.ecommerce.orderservice.dto.request.CancelOrderRequest;
import com.ecommerce.orderservice.dto.response.OrderPageResponse;
import com.ecommerce.orderservice.dto.response.OrderResponse;
import com.ecommerce.orderservice.event.OrderEventPublisher;
import com.ecommerce.orderservice.exception.OrderCancellationException;
import com.ecommerce.orderservice.exception.OrderNotFoundException;
import com.ecommerce.orderservice.model.Address;
import com.ecommerce.orderservice.model.OrderDetail;
import com.ecommerce.orderservice.model.OrderItem;
import com.ecommerce.orderservice.model.OrderStatus;
import com.ecommerce.orderservice.model.OrderTracking;
import com.ecommerce.orderservice.model.PaymentDetails;
import com.ecommerce.orderservice.model.PaymentStatus;
import com.ecommerce.orderservice.model.StatusHistory;
import com.ecommerce.orderservice.model.TrackingTimelineEvent;
import com.ecommerce.orderservice.store.OrderStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
public class OrderServiceImpl implements OrderService {

    private static final Logger log = LoggerFactory.getLogger(OrderServiceImpl.class);

    private final OrderStore orderStore;
    private final OrderEventPublisher orderEventPublisher;

    @Value("${app.orders.seed.enabled:false}")
    private boolean seedEnabled;

    public OrderServiceImpl(OrderStore orderStore,
                            @Autowired(required = false) OrderEventPublisher orderEventPublisher) {
        this.orderStore = orderStore;
        this.orderEventPublisher = orderEventPublisher;
    }

    @Override
    public OrderPageResponse getOrders(String userId,
                                       int page,
                                       int size,
                                       OrderStatus status,
                                       LocalDate startDate,
                                       LocalDate endDate) {
        log.info("OrderServiceImpl::getOrders userId={} page={} size={} status={} startDate={} endDate={}",
                userId, page, size, status, startDate, endDate);

        int safePage = Math.max(page, 0);
        int safeSize = Math.max(size, 1);
        if (seedEnabled) {
            ensureSeedData(userId);
        }

        List<OrderDetail> filtered = orderStore.findByUserId(userId).stream()
                .filter(order -> status == null || order.getStatus() == status)
                .filter(order -> isInDateRange(order, startDate, endDate))
                .collect(Collectors.toList());

        int fromIndex = Math.min(safePage * safeSize, filtered.size());
        int toIndex = Math.min(fromIndex + safeSize, filtered.size());
        List<OrderResponse> content = filtered.subList(fromIndex, toIndex).stream()
                .map(this::toSummary)
                .collect(Collectors.toList());

        int totalPages = filtered.isEmpty() ? 0 : (int) Math.ceil((double) filtered.size() / safeSize);

        OrderPageResponse response = new OrderPageResponse(content, safePage, safeSize, filtered.size(), totalPages);
        log.info("OrderServiceImpl::getOrders completed userId={} returned={} totalElements={}", userId, content.size(), response.getTotalElements());
        return response;
    }

    @Override
    public OrderDetail getOrderById(String userId, String orderId) {
        log.info("OrderServiceImpl::getOrderById userId={} orderId={}", userId, orderId);
        OrderDetail order = orderStore.findByUserIdAndOrderId(userId, orderId)
                .orElseThrow(() -> new OrderNotFoundException(orderId));
        log.info("OrderServiceImpl::getOrderById completed orderId={} status={}", order.getOrderId(), order.getStatus());
        return order;
    }

    @Override
    public OrderResponse cancelOrder(String userId, String orderId, CancelOrderRequest request) {
        log.info("OrderServiceImpl::cancelOrder userId={} orderId={} reason={}", userId, orderId, request.getReason());
        OrderDetail order = getOrderById(userId, orderId);

        if (!canCancel(order.getStatus())) {
            throw new OrderCancellationException("Order cannot be cancelled in current status: " + order.getStatus());
        }

        order.setStatus(OrderStatus.CANCELLED);
        if (order.getPaymentStatus() == PaymentStatus.PAID) {
            order.setPaymentStatus(PaymentStatus.REFUNDED);
        }

        String notes = request.getReason();
        if (request.getAdditionalNotes() != null && !request.getAdditionalNotes().isBlank()) {
            notes = notes + " | " + request.getAdditionalNotes();
        }

        if (order.getStatusHistory() == null) {
            order.setStatusHistory(new ArrayList<>());
        }
        order.getStatusHistory().add(new StatusHistory(OrderStatus.CANCELLED.name(), OffsetDateTime.now(), notes));

        orderStore.save(order);
        publishCancelSafely(order, notes);

        log.info("OrderServiceImpl::cancelOrder completed orderId={} paymentStatus={}", order.getOrderId(), order.getPaymentStatus());
        return toSummary(order);
    }

    @Override
    public OrderTracking getOrderTracking(String userId, String orderId) {
        log.info("OrderServiceImpl::getOrderTracking userId={} orderId={}", userId, orderId);
        OrderDetail order = getOrderById(userId, orderId);

        String shipmentId = "shp_" + order.getOrderId().replace("ord-", "");
        String trackingNumber = "TRK" + order.getOrderNumber().replace("ORD-", "").replace("-", "");
        String carrier = "ShipFast";
        String trackingUrl = "/api/v1/orders/" + order.getOrderId() + "/tracking";
        OffsetDateTime estimated = order.getEstimatedDelivery() == null
                ? OffsetDateTime.now().plusDays(5)
                : order.getEstimatedDelivery().atStartOfDay().atOffset(OffsetDateTime.now().getOffset());

        List<TrackingTimelineEvent> timeline = buildTimeline(order);

        OrderTracking response = new OrderTracking(
                order.getOrderId(),
                order.getOrderNumber(),
                order.getStatus().name(),
                shipmentId,
                trackingNumber,
                carrier,
                trackingUrl,
                estimated,
                timeline
        );

        log.info("OrderServiceImpl::getOrderTracking completed orderId={} timelineEvents={}", orderId, timeline.size());
        return response;
    }

    private boolean isInDateRange(OrderDetail order, LocalDate startDate, LocalDate endDate) {
        if (order.getCreatedAt() == null) {
            return true;
        }
        LocalDate createdDate = order.getCreatedAt().toLocalDate();
        boolean afterStart = startDate == null || !createdDate.isBefore(startDate);
        boolean beforeEnd = endDate == null || !createdDate.isAfter(endDate);
        return afterStart && beforeEnd;
    }

    private boolean canCancel(OrderStatus status) {
        return status == OrderStatus.PENDING || status == OrderStatus.CONFIRMED || status == OrderStatus.PROCESSING;
    }

    private List<TrackingTimelineEvent> buildTimeline(OrderDetail order) {
        List<TrackingTimelineEvent> timeline = new ArrayList<>();

        timeline.add(new TrackingTimelineEvent("ORDER_CREATED", "Warehouse Hub", order.getCreatedAt(), "Order created successfully"));

        if (order.getConfirmedAt() != null) {
            timeline.add(new TrackingTimelineEvent("ORDER_CONFIRMED", "Warehouse Hub", order.getConfirmedAt(), "Order payment confirmed"));
        }

        if (order.getStatusHistory() != null) {
            for (StatusHistory history : order.getStatusHistory()) {
                if (!"ORDER_CREATED".equalsIgnoreCase(history.getStatus()) && !"ORDER_CONFIRMED".equalsIgnoreCase(history.getStatus())) {
                    timeline.add(new TrackingTimelineEvent(history.getStatus(), "Transit", history.getTimestamp(), history.getNotes()));
                }
            }
        }

        return timeline;
    }

    private OrderResponse toSummary(OrderDetail order) {
        return new OrderResponse(
                order.getOrderId(),
                order.getOrderNumber(),
                order.getStatus(),
                order.getPaymentStatus(),
                order.getSubtotal(),
                order.getTaxAmount(),
                order.getShippingCost(),
                order.getDiscountAmount(),
                order.getTotalAmount(),
                order.getCurrency(),
                order.getCreatedAt(),
                order.getConfirmedAt(),
                order.getEstimatedDelivery()
        );
    }

    private void ensureSeedData(String userId) {
        if (!orderStore.findByUserId(userId).isEmpty()) {
            return;
        }

        OffsetDateTime now = OffsetDateTime.now();

        OrderItem item = new OrderItem(
                "item-" + UUID.randomUUID(),
                "prod-sample-tv-1",
                "SKU-SAMPLE-TV-1",
                "Sample Smart TV",
                null,
                1,
                new BigDecimal("799.99"),
                new BigDecimal("799.99"),
                new BigDecimal("0.00"),
                new BigDecimal("80.00")
        );

        OrderDetail sample = new OrderDetail();
        sample.setUserId(userId);
        sample.setOrderId("ord-" + UUID.randomUUID());
        sample.setOrderNumber("ORD-" + System.currentTimeMillis());
        sample.setStatus(OrderStatus.CONFIRMED);
        sample.setPaymentStatus(PaymentStatus.PAID);
        sample.setSubtotal(new BigDecimal("799.99"));
        sample.setDiscountAmount(new BigDecimal("80.00"));
        sample.setShippingCost(new BigDecimal("49.00"));

        BigDecimal taxableBase = sample.getSubtotal().subtract(sample.getDiscountAmount());
        BigDecimal tax = taxableBase.multiply(new BigDecimal("0.18")).setScale(2, RoundingMode.HALF_UP);
        sample.setTaxAmount(tax);
        sample.setTotalAmount(taxableBase.add(sample.getShippingCost()).add(tax).setScale(2, RoundingMode.HALF_UP));

        sample.setCurrency("USD");
        sample.setCreatedAt(now.minusDays(1));
        sample.setConfirmedAt(now.minusDays(1).plusMinutes(2));
        sample.setEstimatedDelivery(LocalDate.now().plusDays(4));
        sample.setItems(List.of(item));
        sample.setShippingAddress(new Address("Integration User", "+12345678901", "123 Main Street", "Apt 1", "New York", "NY", "10001", "USA"));
        sample.setBillingAddress(new Address("Integration User", "+12345678901", "123 Main Street", "Apt 1", "New York", "NY", "10001", "USA"));
        sample.setPaymentDetails(new PaymentDetails("CREDIT_CARD", "4242", "txn-" + UUID.randomUUID(), "Stripe", now.minusDays(1).plusMinutes(1)));
        sample.setStatusHistory(new ArrayList<>(List.of(
                new StatusHistory("ORDER_CREATED", sample.getCreatedAt(), "Order created"),
                new StatusHistory("ORDER_CONFIRMED", sample.getConfirmedAt(), "Payment captured")
        )));

        orderStore.save(sample);
        log.info("OrderServiceImpl::ensureSeedData created sample orderId={} for userId={}", sample.getOrderId(), userId);
    }

    private void publishCancelSafely(OrderDetail order, String reason) {
        if (orderEventPublisher == null) {
            return;
        }
        try {
            orderEventPublisher.publishOrderCancelled(order, reason);
        } catch (Exception ex) {
            log.warn("OrderServiceImpl::publishCancelSafely failed orderId={} message={}", order.getOrderId(), ex.getMessage());
        }
    }
}
