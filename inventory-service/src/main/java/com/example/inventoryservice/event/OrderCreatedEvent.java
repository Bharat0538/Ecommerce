package com.example.inventoryservice.event;

import lombok.Getter;
import lombok.Setter;

import java.util.List;

@Getter
@Setter
public class OrderCreatedEvent {
    private String orderId;
    private String userId;
    private String trxId;
    private String parentTrxId;
    private String subTrxId;
    private List<OrderItem> items;

    @Getter
    @Setter
    public static class OrderItem {
        private String productId;
        private int quantity;
    }
}
