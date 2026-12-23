package com.foliomind.intelligence;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/** Deterministic mock embedding provider for local development and tests. */
@Component
public class MockEmbeddingProvider implements EmbeddingProviderPort {

    private static final int DIMS = 384;

    @Override
    public List<double[]> embed(List<String> texts) {
        List<double[]> out = new ArrayList<>();
        for (String t : texts) {
            double[] v = new double[DIMS];
            int hash = t == null ? 0 : t.hashCode();
            for (int i = 0; i < DIMS; i++) {
                v[i] = ((hash >> i) & 1);
            }
            out.add(v);
        }
        return out;
    }

    @Override
    public int dimensions() {
        return DIMS;
    }
}
