package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.Brand;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface BrandRepository extends JpaRepository<Brand, Long> {
    List<Brand> findByActiveTrue();
    Optional<Brand> findByName(String name);
}
