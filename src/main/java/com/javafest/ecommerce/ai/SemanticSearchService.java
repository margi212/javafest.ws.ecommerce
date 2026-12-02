package com.javafest.ecommerce.ai;

import com.javafest.ecommerce.dto.ProductResponse;
import com.javafest.ecommerce.service.ProductService;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class SemanticSearchService {

    private final VectorStore vectorStore;
    private final ProductService productService;

    public SemanticSearchService(VectorStore vectorStore, ProductService productService) {
        this.vectorStore = vectorStore;
        this.productService = productService;
    }

    public List<ProductResponse> search(String query, int limit) {
        List<Document> hits = vectorStore.similaritySearch(SearchRequest.builder()
            .query(query)
            .topK(limit)
            .filterExpression("type == 'product'")
            .build());
        return hits.stream()
            .map(d -> ((Number) d.getMetadata().get("productId")).longValue())
            .distinct()
            .map(productService::findById)
            .toList();
    }
}
