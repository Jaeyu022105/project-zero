package com.projectzero.mobs.slime;

import com.projectzero.gates.GateRank;

/**
 * The five overworld/gate core-slime variants (DESIGN-DOCUMENT.md §22f).
 */
public enum SlimeKind {
    MANA("mana_slime", GateRank.D, 0x4A90E2, 0xA8E6FF, 20.0, 4.0, 0.25),
    BRINE("brine_slime", GateRank.D, 0xCBD8DE, 0xFFFFFF, 22.0, 4.0, 0.24),
    SULFUR("sulfur_slime", GateRank.C, 0xD9B43A, 0xFF5A1F, 26.0, 5.0, 0.26),
    BOG("bog_slime", GateRank.D, 0x4E6B38, 0x99B85A, 24.0, 4.5, 0.21),
    RIME("rime_slime", GateRank.C, 0x7EC8E3, 0xE6F9FF, 28.0, 5.5, 0.23);

    private final String id;
    private final GateRank rank;
    private final int bodyColor;
    private final int coreColor;
    private final double baseHealth;
    private final double baseAttack;
    private final double baseSpeed;

    SlimeKind(String id, GateRank rank, int bodyColor, int coreColor,
              double baseHealth, double baseAttack, double baseSpeed) {
        this.id = id;
        this.rank = rank;
        this.bodyColor = bodyColor;
        this.coreColor = coreColor;
        this.baseHealth = baseHealth;
        this.baseAttack = baseAttack;
        this.baseSpeed = baseSpeed;
    }

    public String id() { return id; }
    public GateRank rank() { return rank; }
    public int bodyColor() { return bodyColor; }
    public int coreColor() { return coreColor; }
    public double baseHealth() { return baseHealth; }
    public double baseAttack() { return baseAttack; }
    public double baseSpeed() { return baseSpeed; }
}
