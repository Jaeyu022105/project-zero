package com.projectzero.association;

public enum HunterRank {
    E, D, C, B, A, S;
    public static HunterRank rankFor(int level) {
        if (level >= 90) return S;
        if (level >= 70) return A;
        if (level >= 50) return B;
        if (level >= 30) return C;
        if (level >= 15) return D;
        return E;
    }
    public double sellMultiplier() { return 1.0 + ordinal() * 0.05; }
}
