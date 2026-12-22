package com.foliomind.intelligence;

import java.util.List;

/** Embedding port behind a replaceable abstraction (docs 08 §5, ADR-005). */
public interface EmbeddingProviderPort {

    List<double[]> embed(List<String> texts);

    int dimensions();
}
