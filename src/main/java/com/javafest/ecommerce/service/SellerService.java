package com.javafest.ecommerce.service;

import com.javafest.ecommerce.domain.AppUser;
import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.dto.BrandResponse;
import com.javafest.ecommerce.dto.CategoryResponse;
import com.javafest.ecommerce.dto.CreateProductRequest;
import com.javafest.ecommerce.dto.ProductDetailResponse;
import com.javafest.ecommerce.dto.SellerRegistrationRequest;
import com.javafest.ecommerce.dto.SellerResponse;
import com.javafest.ecommerce.domain.Seller;
import com.javafest.ecommerce.repository.AppUserRepository;
import com.javafest.ecommerce.repository.BrandRepository;
import com.javafest.ecommerce.repository.CategoryRepository;
import com.javafest.ecommerce.repository.ProductRepository;
import com.javafest.ecommerce.repository.SellerRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Slf4j
public class SellerService {

    private final SellerRepository sellerRepository;
    private final AppUserRepository userRepository;
    private final ProductRepository productRepository;
    private final BrandRepository brandRepository;
    private final CategoryRepository categoryRepository;

    public SellerService(SellerRepository sellerRepository,
                         AppUserRepository userRepository,
                         ProductRepository productRepository,
                         BrandRepository brandRepository,
                         CategoryRepository categoryRepository) {
        this.sellerRepository = sellerRepository;
        this.userRepository = userRepository;
        this.productRepository = productRepository;
        this.brandRepository = brandRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional
    public SellerResponse registerSeller(SellerRegistrationRequest req) {
        AppUser user = userRepository.findById(req.userId())
            .orElseThrow(() -> new IllegalArgumentException("User not found: " + req.userId()));
        if (sellerRepository.findByUserId(req.userId()).isPresent()) {
            throw new IllegalArgumentException("User is already a seller");
        }
        user.setRole("SELLER");
        userRepository.save(user);

        Seller seller = new Seller();
        seller.setUser(user);
        seller.setStoreName(req.storeName());
        seller.setDescription(req.description());
        seller.setStatus("PENDING");
        return toResponse(sellerRepository.save(seller));
    }

    @Transactional
    public SellerResponse approveSeller(Long sellerId) {
        Seller seller = sellerRepository.findById(sellerId)
            .orElseThrow(() -> new IllegalArgumentException("Seller not found: " + sellerId));
        seller.setStatus("APPROVED");
        log.info("Approved seller id={}", sellerId);
        return toResponse(sellerRepository.save(seller));
    }

    @Transactional(readOnly = true)
    public List<SellerResponse> findAll() {
        return sellerRepository.findAll().stream()
            .map(this::toResponse)
            .toList();
    }

    @Transactional
    public ProductDetailResponse createProduct(CreateProductRequest req) {
        Product product = new Product();
        product.setSku(req.sku());
        product.setName(req.name());
        product.setDescription(req.description());
        product.setPrice(req.price());
        product.setStockQuantity(req.stockQuantity());
        if (req.categoryId() != null) {
            categoryRepository.findById(req.categoryId())
                .ifPresent(product::setCategory);
        }
        if (req.brandId() != null) {
            brandRepository.findById(req.brandId())
                .ifPresent(product::setBrand);
        }
        Product saved = productRepository.save(product);
        log.info("Seller created product sku={}", saved.getSku());
        return toProductDetail(saved);
    }

    @Transactional
    public ProductDetailResponse updateProduct(Long productId, CreateProductRequest req) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        product.setName(req.name());
        product.setDescription(req.description());
        product.setPrice(req.price());
        product.setStockQuantity(req.stockQuantity());
        if (req.categoryId() != null) {
            categoryRepository.findById(req.categoryId()).ifPresent(product::setCategory);
        }
        if (req.brandId() != null) {
            brandRepository.findById(req.brandId()).ifPresent(product::setBrand);
        }
        return toProductDetail(productRepository.save(product));
    }

    @Transactional
    public void deleteProduct(Long productId) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        product.setActive(false);
        productRepository.save(product);
        log.info("Soft-deleted product id={}", productId);
    }

    @Transactional
    public void updateStock(Long productId, int quantity) {
        Product product = productRepository.findById(productId)
            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
        product.setStockQuantity(quantity);
        productRepository.save(product);
    }

    @Transactional(readOnly = true)
    public List<ProductDetailResponse> getLowStockProducts(int threshold) {
        return productRepository.findLowStock(threshold).stream()
            .map(this::toProductDetail)
            .toList();
    }

    @Transactional(readOnly = true)
    public List<BrandResponse> findAllBrands() {
        return brandRepository.findAll().stream()
            .map(b -> new BrandResponse(b.getId(), b.getName(), b.getDescription(), b.getLogoUrl(), b.getActive()))
            .toList();
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> findAllCategories() {
        return categoryRepository.findAll().stream()
            .map(c -> new CategoryResponse(c.getId(), c.getName(), c.getDescription(),
                c.getParent() != null ? c.getParent().getId() : null,
                c.getParent() != null ? c.getParent().getName() : null))
            .toList();
    }

    private SellerResponse toResponse(Seller s) {
        return new SellerResponse(s.getId(), s.getUser().getId(), s.getStoreName(),
            s.getDescription(), s.getStatus(), s.getCreatedAt());
    }

    private ProductDetailResponse toProductDetail(Product p) {
        List<ProductDetailResponse.VariantResponse> variants = p.getVariants().stream()
            .map(v -> new ProductDetailResponse.VariantResponse(v.getId(), v.getSku(),
                v.getSize(), v.getColor(), v.getStorage(), v.getAdditionalPrice(), v.getStockQuantity()))
            .toList();
        return new ProductDetailResponse(
            p.getId(), p.getSku(), p.getName(), p.getDescription(), p.getPrice(),
            p.getStockQuantity(),
            p.getCategory() != null ? p.getCategory().getName() : null,
            p.getBrand() != null ? p.getBrand().getName() : null,
            p.getAvgRating(), p.getReviewCount(), p.getActive(),
            variants, p.getCreatedAt()
        );
    }
}
