package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.Product;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Product p WHERE p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    List<Product> findByActiveTrueOrderByCreatedAtDesc();

    List<Product> findByCategoryIdAndActiveTrue(Long categoryId);

    List<Product> findByBrandIdAndActiveTrue(Long brandId);

    @Query("SELECT p FROM Product p WHERE p.active = TRUE AND " +
           "(LOWER(p.name) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(p.description) LIKE LOWER(CONCAT('%', :keyword, '%')) OR " +
           " LOWER(p.sku) LIKE LOWER(CONCAT('%', :keyword, '%')))")
    List<Product> searchByKeyword(@Param("keyword") String keyword);

    @Query("SELECT p FROM Product p WHERE p.active = TRUE " +
           "AND (:categoryId IS NULL OR p.category.id = :categoryId) " +
           "AND (:brandId    IS NULL OR p.brand.id    = :brandId) " +
           "AND (:minPrice   IS NULL OR p.price >= :minPrice) " +
           "AND (:maxPrice   IS NULL OR p.price <= :maxPrice) " +
           "AND (:minRating  IS NULL OR p.avgRating >= :minRating)")
    List<Product> findWithFilters(
        @Param("categoryId") Long categoryId,
        @Param("brandId")    Long brandId,
        @Param("minPrice")   BigDecimal minPrice,
        @Param("maxPrice")   BigDecimal maxPrice,
        @Param("minRating")  BigDecimal minRating
    );

    @Query("SELECT p FROM Product p WHERE p.active = TRUE AND p.stockQuantity < :threshold")
    List<Product> findLowStock(@Param("threshold") int threshold);
}
