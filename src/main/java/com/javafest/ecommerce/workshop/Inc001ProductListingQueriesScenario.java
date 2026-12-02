package com.javafest.ecommerce.workshop;

import com.javafest.ecommerce.service.ProductService;
import jakarta.persistence.EntityManagerFactory;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.Map;

@Component
public class Inc001ProductListingQueriesScenario extends MeasuredScenario {

    private static final int STATEMENT_THRESHOLD = 2;
    private static final int PROBES = 3;
    private static final int REQUESTS = 40;

    private final ProductService productService;
    private final EntityManagerFactory entityManagerFactory;
    private final WorkshopFixtures fixtures;

    public Inc001ProductListingQueriesScenario(ProductService productService,
                                               EntityManagerFactory entityManagerFactory,
                                               WorkshopFixtures fixtures) {
        this.productService = productService;
        this.entityManagerFactory = entityManagerFactory;
        this.fixtures = fixtures;
    }

    @Override
    public String incidentId() {
        return "INC-ECOM-001";
    }

    @Override
    public LoadResult runLoad(LoadRunner loadRunner) {
        Statistics statistics = entityManagerFactory.unwrap(SessionFactory.class).getStatistics();
        boolean wasEnabled = statistics.isStatisticsEnabled();
        statistics.setStatisticsEnabled(true);
        try {
            long statements = Long.MAX_VALUE;
            int listed = 0;
            for (int probe = 0; probe < PROBES; probe++) {
                long before = statistics.getPrepareStatementCount();
                listed = fixtures.onFreshThread(() -> productService.findAll().size());
                statements = Math.min(statements, statistics.getPrepareStatementCount() - before);
            }
            LoadResult load = loadRunner.run(REQUESTS, 8, Duration.ofSeconds(15), index -> {
                productService.findAll();
                return 200;
            });
            remember(Map.of("statementsPerRequest", statements, "productsListed", listed));
            return load;
        } finally {
            statistics.setStatisticsEnabled(wasEnabled);
        }
    }

    @Override
    public Map<String, Object> collectEvidence(LoadResult load) {
        Map<String, Object> measured = recall();
        Map<String, Object> evidence = baseEvidence(load);
        evidence.put("requests", load.completed());
        evidence.put("productsListed", intOf(measured, "productsListed"));
        evidence.put("statementsPerRequest", longOf(measured, "statementsPerRequest"));
        evidence.put("statementThreshold", STATEMENT_THRESHOLD);
        return evidence;
    }

    @Override
    public WorkshopVerdict decideVerdict(LoadResult load, Map<String, Object> evidence) {
        return longOf(evidence, "statementsPerRequest") > STATEMENT_THRESHOLD
                ? WorkshopVerdict.INCIDENT_REPRODUCED
                : WorkshopVerdict.RESOLVED;
    }
}
