package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.AppUser;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.domain.Wishlist;
import com.javafest.ecommerce.dto.WishlistResponse;
import com.javafest.ecommerce.repository.AppUserRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import com.javafest.ecommerce.repository.WishlistRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class WishlistService {

    private final WishlistRepository wishlistRepository;
    private final AppUserRepository userRepository;
    private final ProductRepository productRepository;

    public WishlistService(WishlistRepository wishlistRepository,
                           AppUserRepository userRepository,
                           ProductRepository productRepository) {
        this.wishlistRepository = wishlistRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
    }

    @Transactional
    public WishlistResponse addToWishlist(Long userId, Long productId) {
        if (wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new IllegalArgumentException("Product already in wishlist");
        }
        AppUser user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        Wishlist wishlist = new Wishlist();
        wishlist.setUser(user);
        wishlist.setProduct(product);
        Wishlist saved = wishlistRepository.save(wishlist);
        log.info("User {} added product {} to wishlist", userId, productId);
        return toResponse(saved);
    }

    @Transactional
    public void removeFromWishlist(Long userId, Long productId) {
        if (!wishlistRepository.existsByUserIdAndProductId(userId, productId)) {
            throw new IllegalArgumentException("Product not in wishlist");
        }
        wishlistRepository.deleteByUserIdAndProductId(userId, productId);
        log.info("User {} removed product {} from wishlist", userId, productId);
    }

    @Transactional(readOnly = true)
    public List<WishlistResponse> getWishlist(Long userId) {
        return wishlistRepository.findByUserId(userId).stream()
            .map(this::toResponse)
            .toList();
    }

    private WishlistResponse toResponse(Wishlist w) {
        return new WishlistResponse(
            w.getId(), w.getProduct().getId(), w.getProduct().getName(),
            w.getProduct().getSku(), w.getProduct().getPrice(), w.getCreatedAt()
        );
    }
}
