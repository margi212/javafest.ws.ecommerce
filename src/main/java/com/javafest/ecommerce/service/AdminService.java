package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.Order;
import com.javafest.ecommerce.domain.OrderStatus;
import com.javafest.ecommerce.dto.AdminRevenueReport;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.dto.UserResponse;
import com.javafest.ecommerce.repository.AppUserRepository;
import com.javafest.ecommerce.repository.OrderRepository;
import com.javafest.ecommerce.repository.SellerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Slf4j
public class AdminService {

    private final AppUserRepository userRepository;
    private final OrderRepository orderRepository;
    private final SellerRepository sellerRepository;

    public AdminService(AppUserRepository userRepository,
                        OrderRepository orderRepository,
                        SellerRepository sellerRepository) {
        this.userRepository = userRepository;
        this.orderRepository = orderRepository;
        this.sellerRepository = sellerRepository;
    }

    @Transactional(readOnly = true)
    public AdminRevenueReport generateRevenueReport() {
        List<Order> allOrders = orderRepository.findAll();
        long total = allOrders.size();
        BigDecimal revenue = allOrders.stream()
            .filter(o -> o.getStatus() != OrderStatus.CANCELLED && o.getStatus() != OrderStatus.FAILED)
            .map(Order::getTotalAmount)
            .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal avg = total > 0
            ? revenue.divide(BigDecimal.valueOf(total), 2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO;
        long customers = userRepository.findAll().stream()
            .filter(u -> "CUSTOMER".equals(u.getRole())).count();
        long sellers = sellerRepository.count();
        long pending = allOrders.stream()
            .filter(o -> o.getStatus() == OrderStatus.PENDING).count();
        long cancelled = allOrders.stream()
            .filter(o -> o.getStatus() == OrderStatus.CANCELLED).count();
        return new AdminRevenueReport(total, revenue, avg, customers, sellers, pending, cancelled);
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAllCustomers() {
        return userRepository.findAll().stream()
            .filter(u -> "CUSTOMER".equals(u.getRole()))
            .map(u -> new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(),
                u.getPhone(), u.getRole(), u.getProvider(), u.getVerified(), u.getActive(), u.getCreatedAt()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<UserResponse> findAllSellers() {
        return userRepository.findAll().stream()
            .filter(u -> "SELLER".equals(u.getRole()))
            .map(u -> new UserResponse(u.getId(), u.getEmail(), u.getFirstName(), u.getLastName(),
                u.getPhone(), u.getRole(), u.getProvider(), u.getVerified(), u.getActive(), u.getCreatedAt()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> getAllOrders() {
        return orderRepository.findAll().stream()
            .map(this::toOrderResponse)
            .toList();
    }

    @Transactional
    public OrderResponse approveReturn(String orderReference) {
        Order order = orderRepository.findByOrderReference(orderReference)
            .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderReference));
        order.setStatus(OrderStatus.RETURNED);
        return toOrderResponse(orderRepository.save(order));
    }

    @Transactional
    public OrderResponse resolveDispute(String orderReference, String resolution) {
        Order order = orderRepository.findByOrderReference(orderReference)
            .orElseThrow(() -> new IllegalArgumentException("Order not found: " + orderReference));
        log.info("Dispute resolved for order {} with resolution: {}", orderReference, resolution);
        return toOrderResponse(order);
    }

    private OrderResponse toOrderResponse(Order order) {
        List<OrderResponse.OrderItemResponse> items = order.getItems().stream()
            .map(item -> new OrderResponse.OrderItemResponse(
                item.getProduct().getId(), item.getProduct().getName(),
                item.getProduct().getSku(), item.getQuantity(), item.getUnitPrice()))
            .toList();
        return new OrderResponse(order.getId(), order.getOrderReference(), order.getCustomerId(),
            order.getStatus(), order.getTotalAmount(), items, order.getCreatedAt());
    }
}
