package com.example.inventoryservice.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReservationFailedEvent {
    private String orderId;
    private String reason;
    private String trxId;
    private String parentTrxId;
    private String subTrxId;

    public ReservationFailedEvent(String orderId, String reason) {
        this.orderId = orderId;
        this.reason = reason;
    }

    public ReservationFailedEvent(String orderId, String reason, String trxId, String parentTrxId, String subTrxId) {
        this.orderId = orderId;
        this.reason = reason;
        this.trxId = trxId;
        this.parentTrxId = parentTrxId;
        this.subTrxId = subTrxId;
    }
}
