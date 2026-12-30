package com.projectzero.worldgen.town;

import com.projectzero.arena.ArenaDesk;
import com.projectzero.auction.AuctionDesk;
import com.projectzero.board.BoardService;
import com.projectzero.curio.CurioDesk;
import com.projectzero.land.LandDesk;
import com.projectzero.land.build.BuilderDesk;
import org.jetbrains.annotations.Nullable;

/** Which window the keeper of a stall or hall opens (DESIGN-DOCUMENT §16d, §16e). */
public final class TownDesks {
    private TownDesks() {}

    public static @Nullable BoardService.Desk of(TownsfolkEntity folk) {
        String town = folk.npcPlaces().townId();
        return switch (folk.job()) {
            case REALTOR -> new LandDesk(town);
            case BUILDER -> new BuilderDesk(town);
            case AUCTIONEER -> new AuctionDesk();
            case ARENA_MASTER -> new ArenaDesk(folk);
            case CURIO_DEALER -> new CurioDesk(town);
            case OATHBINDER, MANA_ENGINEER, SKY_MONK, RUNE_CARVER -> new CivCrafts(folk.job());
            default -> null;
        };
    }
}
