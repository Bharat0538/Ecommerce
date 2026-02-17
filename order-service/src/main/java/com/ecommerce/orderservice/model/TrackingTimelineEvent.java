package com.ecommerce.orderservice.model;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.OffsetDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class TrackingTimelineEvent {
    private String status;
    private String location;
    private OffsetDateTime timestamp;
    private String description;
}
