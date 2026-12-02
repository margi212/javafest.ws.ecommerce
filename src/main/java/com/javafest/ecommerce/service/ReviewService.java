package com.javafest.ecommerce.service;

import com.javafest.ecommerce.ai.KnowledgeBaseIndexer;
import com.javafest.ecommerce.domain.AppUser;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.domain.ProductReview;
import com.javafest.ecommerce.dto.ReviewRequest;
import com.javafest.ecommerce.dto.ReviewResponse;
import com.javafest.ecommerce.repository.AppUserRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import com.javafest.ecommerce.repository.ProductReviewRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@Slf4j
public class ReviewService {

    private final ProductReviewRepository reviewRepository;
    private final ProductRepository productRepository;
    private final AppUserRepository userRepository;
    private final ObjectProvider<KnowledgeBaseIndexer> knowledgeBaseIndexer;

    public ReviewService(ProductReviewRepository reviewRepository,
                         ProductRepository productRepository,
                         AppUserRepository userRepository,
                         ObjectProvider<KnowledgeBaseIndexer> knowledgeBaseIndexer) {
        this.reviewRepository = reviewRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.knowledgeBaseIndexer = knowledgeBaseIndexer;
    }

    @Transactional
    public ReviewResponse createReview(Long productId, Long userId, ReviewRequest req) {
        if (req.rating() < 1 || req.rating() > 5) {
            throw new IllegalArgumentException("Rating must be between 1 and 5");
        }
        if (reviewRepository.findByProductIdAndUserId(productId, userId).isPresent()) {
            throw new IllegalArgumentException("User has already reviewed this product");
        }
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        AppUser user = userRepository.findById(userId)
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + userId));

        ProductReview review = new ProductReview();
        review.setProduct(product);
        review.setUser(user);
        review.setRating(req.rating());
        review.setTitle(req.title());
        review.setBody(req.body());
        ProductReview saved = reviewRepository.save(review);

        recalculateProductRating(product);
        knowledgeBaseIndexer.ifAvailable(indexer -> indexer.indexReviewAfterCommit(saved));
        log.info("Review created for product {} by user {}", productId, userId);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public List<ReviewResponse> getProductReviews(Long productId) {
        return reviewRepository.findByProductIdOrderByCreatedAtDesc(productId).stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public void deleteReview(Long reviewId) {
        ProductReview review = reviewRepository.findById(reviewId)
            .orElseThrow(() -> new IllegalArgumentException("Review not found: " + reviewId));
        Product product = review.getProduct();
        reviewRepository.delete(review);
        recalculateProductRating(product);
    }

    private void recalculateProductRating(Product product) {
        Double avg = reviewRepository.avgRatingByProductId(product.getId());
        Long count = reviewRepository.countByProductId(product.getId());
        product.setAvgRating(avg != null
            ? BigDecimal.valueOf(avg).setScale(2, RoundingMode.HALF_UP)
            : BigDecimal.ZERO);
        product.setReviewCount(count != null ? count.intValue() : 0);
        productRepository.save(product);
    }

    private ReviewResponse toResponse(ProductReview r) {
        String displayName = r.getUser().getFirstName() + " " + r.getUser().getLastName().charAt(0) + ".";
        return new ReviewResponse(r.getId(), r.getProduct().getId(), r.getUser().getId(),
            displayName, r.getRating(), r.getTitle(), r.getBody(), r.getVerifiedPurchase(), r.getCreatedAt());
    }
}
