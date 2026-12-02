package com.javafest.ecommerce.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class ProductVectorIndex {

    public record Document(String id, String text) {}

    private record Entry(String id, double[] vector) {}

    private final String embeddingModel;
    private final HashingEmbedder embedder;
    private final List<Entry> entries = new ArrayList<>();

    public ProductVectorIndex(String embeddingModel, int dimensions, List<Document> documents) {
        this.embeddingModel = embeddingModel;
        this.embedder = new HashingEmbedder(embeddingModel, dimensions);
        documents.forEach(d -> entries.add(new Entry(d.id(), embedder.embed(d.text()))));
    }

    public String embeddingModel() {
        return embeddingModel;
    }

    public int dimensions() {
        return embedder.dimensions();
    }

    public List<String> nearest(double[] queryVector, int limit) {
        return entries.stream()
                .sorted(Comparator.comparingDouble((Entry e) -> HashingEmbedder.cosine(queryVector, e.vector())).reversed())
                .limit(limit)
                .map(Entry::id)
                .toList();
    }
}
