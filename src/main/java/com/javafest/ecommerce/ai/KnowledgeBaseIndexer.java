package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.domain.Product;
import com.javafest.ecommerce.domain.ProductReview;
import com.javafest.ecommerce.repository.ProductRepository;
import com.javafest.ecommerce.repository.ProductReviewRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Component
@Profile("!test")
@Slf4j
public class KnowledgeBaseIndexer implements ApplicationRunner {

    private final VectorStore vectorStore;
    private final ProductRepository productRepository;
    private final ProductReviewRepository reviewRepository;
    private final TransactionTemplate transactionTemplate;
    private final boolean enabled;

    public KnowledgeBaseIndexer(VectorStore vectorStore,
                                ProductRepository productRepository,
                                ProductReviewRepository reviewRepository,
                                PlatformTransactionManager transactionManager,
                                @Value("${workshop.ai.index-on-startup:true}") boolean enabled) {
        this.vectorStore = vectorStore;
        this.productRepository = productRepository;
        this.reviewRepository = reviewRepository;
        this.transactionTemplate = new TransactionTemplate(transactionManager);
        this.transactionTemplate.setReadOnly(true);
        this.enabled = enabled;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (!enabled) {
            return;
        }
        try {
            List<Document> documents = transactionTemplate.execute(status -> {
                List<Document> collected = new ArrayList<>();
                collected.addAll(productDocuments());
                collected.addAll(reviewDocuments());
                return collected;
            });
            documents.addAll(runbookDocuments());
            documents.addAll(policyDocuments());
            vectorStore.add(documents);
            log.info("Indexed {} documents into the vector store", documents.size());
        } catch (Exception e) {
            log.warn("Knowledge base indexing skipped: {}", e.getMessage());
        }
    }

    private List<Document> productDocuments() {
        return productRepository.findAll().stream()
            .map(this::toDocument)
            .toList();
    }

    private Document toDocument(Product p) {
        String text = "%s (SKU %s). %s Price: %s INR. In stock: %d."
            .formatted(p.getName(), p.getSku(), p.getDescription(), p.getPrice(), p.getStockQuantity());
        return new Document(id("product", p.getId().toString()), text,
            Map.of("type", "product", "productId", p.getId()));
    }

    private List<Document> reviewDocuments() {
        return reviewRepository.findAll().stream()
            .map(this::toDocument)
            .toList();
    }

    private Document toDocument(ProductReview r) {
        String text = "Review of product %d, %d stars. %s. %s"
            .formatted(r.getProduct().getId(), r.getRating(), r.getTitle(), r.getBody());
        return new Document(id("review", r.getId().toString()), text,
            Map.of("type", "review", "productId", r.getProduct().getId()));
    }

    private List<Document> runbookDocuments() throws Exception {
        List<Document> documents = new ArrayList<>();
        for (Resource resource : new PathMatchingResourcePatternResolver().getResources("classpath:ai/runbooks/*.md")) {
            String name = resource.getFilename();
            String text = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            documents.add(new Document(id("runbook", name), text, Map.of(
                "type", "runbook",
                "source", name,
                "version", header(text, "Version"),
                "status", header(text, "Status"),
                "service", header(text, "Service"))));
        }
        return documents;
    }

    private List<Document> policyDocuments() throws Exception {
        List<Document> documents = new ArrayList<>();
        for (Resource resource : new PathMatchingResourcePatternResolver().getResources("classpath:ai/policies/*.md")) {
            String name = resource.getFilename();
            String text = new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            documents.add(new Document(id("policy", name), text, Map.of("type", "policy", "source", name)));
        }
        return documents;
    }

    private String header(String text, String key) {
        return text.lines()
            .filter(l -> l.startsWith(key + ":"))
            .map(l -> l.substring(key.length() + 1).trim())
            .findFirst()
            .orElse("");
    }

    public void indexReviewAfterCommit(ProductReview review) {
        Document document = toDocument(review);
        Runnable task = () -> {
            try {
                vectorStore.add(List.of(document));
            } catch (Exception e) {
                log.warn("Review {} not indexed: {}", review.getId(), e.getMessage());
            }
        };
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    task.run();
                }
            });
        } else {
            task.run();
        }
    }

    private String id(String type, String key) {
        return UUID.nameUUIDFromBytes((type + ":" + key).getBytes(StandardCharsets.UTF_8)).toString();
    }
}
