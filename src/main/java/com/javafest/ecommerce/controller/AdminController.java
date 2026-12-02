package com.javafest.ecommerce.controller;

import com.javafest.ecommerce.dto.AdminRevenueReport;
import com.javafest.ecommerce.dto.CouponRequest;
import com.javafest.ecommerce.dto.CouponResponse;
import com.javafest.ecommerce.dto.OrderResponse;
import com.javafest.ecommerce.dto.UserResponse;
import com.javafest.ecommerce.service.AdminService;
import com.javafest.ecommerce.service.CouponService;
import com.javafest.ecommerce.service.SellerService;
import com.javafest.ecommerce.service.UserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/admin")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;
    private final CouponService couponService;
    private final SellerService sellerService;

    public AdminController(AdminService adminService, UserService userService,
                           CouponService couponService, SellerService sellerService) {
        this.adminService = adminService;
        this.userService = userService;
        this.couponService = couponService;
        this.sellerService = sellerService;
    }

    @GetMapping("/reports/revenue")
    public ResponseEntity<AdminRevenueReport> revenueReport() {
        return ResponseEntity.ok(adminService.generateRevenueReport());
    }

    @GetMapping("/users/customers")
    public ResponseEntity<List<UserResponse>> getCustomers() {
        return ResponseEntity.ok(adminService.findAllCustomers());
    }

    @GetMapping("/users/sellers")
    public ResponseEntity<List<UserResponse>> getSellers() {
        return ResponseEntity.ok(adminService.findAllSellers());
    }

    @GetMapping("/users")
    public ResponseEntity<List<UserResponse>> getAllUsers() {
        return ResponseEntity.ok(userService.findAllUsers());
    }

    @PatchMapping("/users/{userId}/block")
    public ResponseEntity<Void> blockUser(@PathVariable Long userId) {
        userService.blockUser(userId);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/users/{userId}/unblock")
    public ResponseEntity<Void> unblockUser(@PathVariable Long userId) {
        userService.unblockUser(userId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping("/orders")
    public ResponseEntity<List<OrderResponse>> getAllOrders() {
        return ResponseEntity.ok(adminService.getAllOrders());
    }

    @PatchMapping("/orders/{reference}/return/approve")
    public ResponseEntity<OrderResponse> approveReturn(@PathVariable String reference) {
        return ResponseEntity.ok(adminService.approveReturn(reference));
    }

    @PatchMapping("/orders/{reference}/dispute/resolve")
    public ResponseEntity<OrderResponse> resolveDispute(@PathVariable String reference,
                                                        @RequestParam String resolution) {
        return ResponseEntity.ok(adminService.resolveDispute(reference, resolution));
    }

    @PostMapping("/coupons")
    public ResponseEntity<CouponResponse> createCoupon(@RequestBody CouponRequest req) {
        return ResponseEntity.ok(couponService.createCoupon(req));
    }

    @GetMapping("/coupons")
    public ResponseEntity<List<CouponResponse>> getAllCoupons() {
        return ResponseEntity.ok(couponService.findAll());
    }

    @PatchMapping("/coupons/{id}/deactivate")
    public ResponseEntity<Void> deactivateCoupon(@PathVariable Long id) {
        couponService.deactivateCoupon(id);
        return ResponseEntity.noContent().build();
    }

    @PatchMapping("/sellers/{sellerId}/approve")
    public ResponseEntity<Void> approveSeller(@PathVariable Long sellerId) {
        sellerService.approveSeller(sellerId);
        return ResponseEntity.noContent().build();
    }
}
