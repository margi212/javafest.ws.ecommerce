package com.javafest.ecommerce.domain;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.LocalDateTime;

@Entity
@Table(name = "checkout_failure",
    indexes = @Index(name = "idx_checkout_failure_created", columnList = "created_at"))
@Getter
@Setter
@NoArgsConstructor
public class CheckoutFailure {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "customer_id", length = 100)
    private String customerId;

    @Column(name = "error_type", nullable = false, length = 100)
    private String errorType;

    @Column(length = 500)
    private String message;

    @Column(length = 2000)
    private String analysis;

    @Column(name = "created_at", updatable = false)
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
    }
}
