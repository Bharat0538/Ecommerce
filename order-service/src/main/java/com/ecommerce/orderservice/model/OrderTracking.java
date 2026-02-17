package com.ecommerce.orderservice.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;
import java.util.List;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class OrderTracking {
    private String orderId;
    private String orderNumber;
    private String status;
    private String shipmentId;
    private String trackingNumber;
    private String carrier;
    private String trackingUrl;
    private OffsetDateTime estimatedDelivery;
    private List<TrackingTimelineEvent> timeline;
}
