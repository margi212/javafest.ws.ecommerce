package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.PaymentRecord;
import com.javafest.ecommerce.domain.PaymentStatus;
import com.javafest.ecommerce.dto.PaymentRequest;
import com.javafest.ecommerce.dto.PaymentResponse;
import com.javafest.ecommerce.repository.PaymentRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class PaymentService {

    private final PaymentRepository paymentRepository;
    private final MeterRegistry meterRegistry;

    public PaymentService(PaymentRepository paymentRepository,
                          MeterRegistry meterRegistry) {
        this.paymentRepository = paymentRepository;
        this.meterRegistry = meterRegistry;
    }

    @Transactional
    public PaymentResponse processPayment(PaymentRequest request) {
        log.info("Processing payment for order={} idempotencyKey={} amount={}",
            request.orderReference(), request.idempotencyKey(), request.amount());

        List<PaymentRecord> existing = paymentRepository.findByIdempotencyKey(request.idempotencyKey());
        if (!existing.isEmpty()) {
            PaymentRecord first = existing.get(0);
            log.info("Idempotency hit: returning existing payment id={} for key={}",
                first.getId(), request.idempotencyKey());
            return toResponse(first);
        }

        String gatewayTxnId = "GW-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12).toUpperCase();

        PaymentRecord record = new PaymentRecord();
        record.setOrderReference(request.orderReference());
        record.setIdempotencyKey(request.idempotencyKey());
        record.setAmount(request.amount());
        record.setCurrency(request.currency() != null ? request.currency() : "INR");
        record.setGatewayTransactionId(gatewayTxnId);
        record.setStatus(PaymentStatus.CAPTURED);
        record.setRetryCount(0);

        PaymentRecord saved = paymentRepository.save(record);

        Counter.builder("ecommerce.payments.captured")
            .tag("currency", record.getCurrency())
            .description("Total payment captures processed")
            .register(meterRegistry)
            .increment();

        log.info("Payment captured: id={} order={} txn={} amount={}",
            saved.getId(), saved.getOrderReference(), gatewayTxnId, saved.getAmount());

        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<PaymentResponse> findByOrderReference(String orderReference) {
        return paymentRepository.findByOrderReference(orderReference)
            .stream().map(this::toResponse).toList();
    }

    private PaymentResponse toResponse(PaymentRecord r) {
        return new PaymentResponse(
            r.getId(),
            r.getOrderReference(),
            r.getIdempotencyKey(),
            r.getAmount(),
            r.getCurrency(),
            r.getGatewayTransactionId(),
            r.getStatus(),
            r.getRetryCount(),
            r.getCreatedAt()
        );
    }
}
