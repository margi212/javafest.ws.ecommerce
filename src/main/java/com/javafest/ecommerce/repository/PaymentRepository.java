package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.PaymentRecord;
import com.javafest.ecommerce.domain.PaymentStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PaymentRepository extends JpaRepository<PaymentRecord, Long> {

    List<PaymentRecord> findByOrderReference(String orderReference);

    List<PaymentRecord> findByIdempotencyKey(String idempotencyKey);

    @Query("SELECT COUNT(p) FROM PaymentRecord p WHERE p.orderReference = :ref AND p.status = :status")
    long countByOrderReferenceAndStatus(@Param("ref") String orderReference,
                                        @Param("status") PaymentStatus status);
}
