package com.example.inventoryservice.event;

import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ReservationSuccessEvent {
    private String orderId;
    private String reservationId;
    private String trxId;
    private String parentTrxId;
    private String subTrxId;

    public ReservationSuccessEvent(String orderId, String reservationId) {
        this.orderId = orderId;
        this.reservationId = reservationId;
    }

    public ReservationSuccessEvent(String orderId, String reservationId, String trxId, String parentTrxId, String subTrxId) {
        this.orderId = orderId;
        this.reservationId = reservationId;
        this.trxId = trxId;
        this.parentTrxId = parentTrxId;
        this.subTrxId = subTrxId;
    }
}
