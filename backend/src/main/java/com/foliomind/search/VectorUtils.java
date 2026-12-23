package com.foliomind.search;

/** Helpers for pgvector literal formatting. */
public final class VectorUtils {

    private VectorUtils() {
    }

    /** Formats a double[] as a pgvector literal, e.g. {@code [0.1,0.2,0.3]}. */
    public static String toLiteral(double[] v) {
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < v.length; i++) {
            if (i > 0) sb.append(',');
            sb.append(v[i]);
        }
        return sb.append(']').toString();
    }
}
