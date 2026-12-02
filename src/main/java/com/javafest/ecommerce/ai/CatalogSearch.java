package com.javafest.ecommerce.ai;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class CatalogSearch {

    public record SearchOutcome(List<String> ids, boolean modelMismatchDetected) {}

    public SearchOutcome search(ProductVectorIndex index, String queryModel, String query, int limit) {
        double[] vector = new HashingEmbedder(queryModel, index.dimensions()).embed(query);
        return new SearchOutcome(index.nearest(vector, limit), false);
    }
}
