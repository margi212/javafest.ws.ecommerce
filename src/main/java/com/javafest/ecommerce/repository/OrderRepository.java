package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.domain.OrderStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface OrderRepository extends JpaRepository<Order, Long> {

    Optional<Order> findByOrderReference(String orderReference);

    List<Order> findByCustomerId(String customerId);

    List<Order> findByStatus(OrderStatus status);

    long countByStatus(OrderStatus status);
}
