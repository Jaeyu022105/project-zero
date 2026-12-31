package com.projectzero.peoples;

import com.projectzero.standing.StandingService;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** The peoples of the world besides the human towns (DESIGN-DOCUMENT.md §51). Each has settlements of its own kind. */
public enum People implements StringRepresentable {
    ELVES(StandingService.FACTION_ELVES, new String[]{
            "Aelith", "Caerwyn", "Ilvane", "Saerel", "Thalien", "Miravel", "Oruneth", "Vessarin", "Lirael", "Faenor",
            "Ysilde", "Corathil", "Nimriel", "Tavaris", "Elunore", "Sylvarin", "Ithrael", "Maelis", "Riandur", "Oselle"}),
    DWARVES(StandingService.FACTION_DWARVES, new String[]{
            "Borga", "Dunmar", "Hrodda", "Kettil", "Orsk", "Brunna", "Thrain", "Magda", "Skarn", "Ulfra",
            "Gorm", "Runa", "Haldor", "Tova", "Brokk", "Sigga", "Durn", "Astra", "Vigmar", "Yrsa"});

    private final String faction;
    private final String[] names;

    People(String faction, String[] names) {
        this.faction = faction;
        this.names = names;
    }

    /** Id of the faction in data/projectzero/factions, also this people's name in data. */
    public String faction() { return faction; }

    public Component displayName() { return Component.translatable("faction.projectzero." + faction); }

    String name(int hash) { return names[Math.floorMod(hash, names.length)]; }

    @Override
    public String getSerializedName() { return faction; }
}
