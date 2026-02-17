package com.ecommerce.paymentservice.event;

import com.ecommerce.paymentservice.model.PaymentTransaction;
import com.ecommerce.paymentservice.model.Refund;
import org.springframework.stereotype.Component;

@Component
public class NoOpPaymentEventPublisher implements PaymentEventPublisher {
    @Override
    public void publishPaymentInitiated(PaymentTransaction transaction) {
        // no-op for local/dev
    }

    @Override
    public void publishPaymentCompleted(PaymentTransaction transaction) {
        // no-op for local/dev
    }

    @Override
    public void publishPaymentFailed(PaymentTransaction transaction) {
        // no-op for local/dev
    }

    @Override
    public void publishRefundInitiated(Refund refund) {
        // no-op for local/dev
    }

    @Override
    public void publishRefundCompleted(Refund refund) {
        // no-op for local/dev
    }
}
