package com.javafest.ecommerce.repository;

import com.javafest.ecommerce.domain.Campaign;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.time.LocalDateTime;
import java.util.List;

public interface CampaignRepository extends JpaRepository<Campaign, Long> {
    @Query("SELECT c FROM Campaign c WHERE c.active = TRUE AND c.startsAt <= :now AND c.endsAt >= :now")
    List<Campaign> findActiveCampaigns(LocalDateTime now);
}
