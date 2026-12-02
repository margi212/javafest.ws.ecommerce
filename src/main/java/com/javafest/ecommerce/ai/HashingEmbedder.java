package com.javafest.ecommerce.ai;

import java.util.Locale;

public final class HashingEmbedder {

    private final String modelId;
    private final int dimensions;

    public HashingEmbedder(String modelId, int dimensions) {
        this.modelId = modelId;
        this.dimensions = dimensions;
    }

    public String modelId() {
        return modelId;
    }

    public int dimensions() {
        return dimensions;
    }

    public double[] embed(String text) {
        double[] vector = new double[dimensions];
        for (String token : text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+")) {
            if (token.isEmpty()) {
                continue;
            }
            long mixed = mix((modelId + "|" + token).hashCode());
            int bucket = (int) Math.floorMod(mixed, (long) dimensions);
            vector[bucket] += ((mixed >>> 40) & 1L) == 0L ? 1.0 : -1.0;
        }
        return vector;
    }

    public static double cosine(double[] a, double[] b) {
        double dot = 0;
        double normA = 0;
        double normB = 0;
        for (int i = 0; i < a.length; i++) {
            dot += a[i] * b[i];
            normA += a[i] * a[i];
            normB += b[i] * b[i];
        }
        return normA == 0 || normB == 0 ? 0 : dot / (Math.sqrt(normA) * Math.sqrt(normB));
    }

    private static long mix(long seed) {
        long z = seed + 0x9E3779B97F4A7C15L;
        z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
        z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
        return z ^ (z >>> 31);
    }
}
