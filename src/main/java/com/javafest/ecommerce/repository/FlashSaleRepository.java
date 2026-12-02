package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.FlashSale;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface FlashSaleRepository extends JpaRepository<FlashSale, Long> {
    @Query("SELECT f FROM FlashSale f WHERE f.active = TRUE AND f.startsAt <= :now AND f.endsAt >= :now")
    List<FlashSale> findActiveSales(LocalDateTime now);
}
