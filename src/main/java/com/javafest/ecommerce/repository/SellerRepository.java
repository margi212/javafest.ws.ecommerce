package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.Seller;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface SellerRepository extends JpaRepository<Seller, Long> {
    Optional<Seller> findByUserId(Long userId);
    Optional<Seller> findByUserIdAndStatus(Long userId, String status);
}
