package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.Referral;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ReferralRepository extends JpaRepository<Referral, Long> {
    List<Referral> findByReferrerId(Long referrerId);
    boolean existsByReferrerIdAndReferredEmail(Long referrerId, String referredEmail);
}
