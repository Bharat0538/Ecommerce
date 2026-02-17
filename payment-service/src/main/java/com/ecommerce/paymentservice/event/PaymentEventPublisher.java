package com.ecommerce.paymentservice.event;

import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.Refund;

public interface PaymentEventPublisher {
    void publishPaymentInitiated(PaymentTransaction transaction);

    void publishPaymentCompleted(PaymentTransaction transaction);

    void publishPaymentFailed(PaymentTransaction transaction);

    void publishRefundInitiated(Refund refund);

    void publishRefundCompleted(Refund refund);
}
