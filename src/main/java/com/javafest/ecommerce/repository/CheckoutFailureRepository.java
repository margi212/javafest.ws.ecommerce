package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.CheckoutFailure;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface CheckoutFailureRepository extends JpaRepository<CheckoutFailure, Long> {

    List<CheckoutFailure> findTop10ByOrderByCreatedAtDesc();

    List<CheckoutFailure> findByCustomerId(String customerId);
}
