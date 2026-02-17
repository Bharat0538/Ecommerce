package com.ecommerce.paymentservice.controller;

import com.ecommerce.paymentservice.dto.request.ProcessPaymentRequest;
import com.ecommerce.paymentservice.dto.request.RefundRequest;
import com.ecommerce.paymentservice.dto.response.PaymentTransactionResponse;
import com.ecommerce.paymentservice.dto.response.RefundResponse;
import com.ecommerce.paymentservice.service.PaymentService;
import jakarta.validation.Valid;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/payments")
public class PaymentController {

    private static final Logger log = LoggerFactory.getLogger(PaymentController.class);

    private final PaymentService paymentService;

    public PaymentController(PaymentService paymentService) {
        this.paymentService = paymentService;
    }

    @PostMapping("/process")
    public PaymentTransactionResponse process(Authentication authentication,
                                              @Valid @RequestBody ProcessPaymentRequest request) {
        String userId = authentication.getName();
        log.info("PaymentController::process userId={} orderId={} method={} amount={}",
                userId, request.getOrderId(), request.getPaymentMethod(), request.getAmount());
        return paymentService.processPayment(userId, request);
    }

    @GetMapping("/transactions/{transactionId}")
    public PaymentTransactionResponse getTransaction(Authentication authentication,
                                                     @PathVariable String transactionId) {
        String userId = authentication.getName();
        log.info("PaymentController::getTransaction userId={} transactionId={}", userId, transactionId);
        return paymentService.getTransaction(userId, transactionId);
    }

    @GetMapping("/orders/{orderId}/transactions")
    public List<PaymentTransactionResponse> getOrderTransactions(Authentication authentication,
                                                                 @PathVariable String orderId) {
        String userId = authentication.getName();
        log.info("PaymentController::getOrderTransactions userId={} orderId={}", userId, orderId);
        return paymentService.getTransactionsByOrder(userId, orderId);
    }

    @PostMapping("/refunds")
    public RefundResponse refund(Authentication authentication,
                                 @Valid @RequestBody RefundRequest request) {
        String userId = authentication.getName();
        log.info("PaymentController::refund userId={} transactionId={} amount={}",
                userId, request.getTransactionId(), request.getRefundAmount());
        return paymentService.refund(userId, request);
    }

    @GetMapping("/refunds/{refundId}")
    public RefundResponse getRefund(Authentication authentication,
                                    @PathVariable String refundId) {
        String userId = authentication.getName();
        log.info("PaymentController::getRefund userId={} refundId={}", userId, refundId);
        return paymentService.getRefund(userId, refundId);
    }
}
