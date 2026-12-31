package com.projectzero.hired;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.economy.WalletService;
import com.projectzero.gates.DungeonSavedData;
import com.projectzero.gates.GateDungeonArena;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.GateService;
import com.projectzero.gates.hidden.HiddenDungeonSavedData;
import com.projectzero.gates.red.RedGateService;
import com.projectzero.registry.ModItems;
import com.projectzero.registry.ModSystemContent;
import com.projectzero.sudden.SuddenQuests;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import com.projectzero.worldgen.continent.Continent;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Contracts with hired hunters (DESIGN-DOCUMENT.md §51d): one team for each player, kept with the world. Its members follow into gates,
 * dig in the boss's cave once it has fallen and then go home. Now and then the whole team belongs to the Ashen Hand.
 */
public final class HiredTeams extends SavedData {
    private static final String NAME = ProjectZero.MOD_ID + "_hired_teams";
    private static final String[] NAMES = {"Maren", "Oswin", "Halda", "Brack", "Ilse", "Tovin", "Renna", "Cadoc", "Sif", "Edrin", "Lotte", "Harrow", "Yara", "Piers", "Wilda", "Joss",
            "Neve", "Orrin", "Tilda", "Kestrel", "Anselm", "Bryn", "Dorea", "Fenwick", "Greta", "Hollis", "Imre", "Katrin", "Ludo", "Mirelle"};
    static final int SKINS = 3;

    static final class Member {
        HiredRole role;
        String name;
        int skin;
        float health = 1;
        boolean alive = true;
        @Nullable HiredHunterEntity body;
    }

    static final class Team {
        GateRank rank = GateRank.E;
        final List<Member> members = new ArrayList<>();
        long until, fee;
        boolean traitors, cleared;
        /** Seconds since the boss fell, and since they came back out into the open. */
        int after, out;
        @Nullable Vec3 where;
    }

    private final Map<UUID, Team> teams = new HashMap<>();
    /** How many teams each player has hired so far. */
    private final Map<UUID, Integer> hired = new HashMap<>();

    static HiredTeams get(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(HiredTeams::new, HiredTeams::load, null), NAME);
    }

    static @Nullable Team team(ServerPlayer p) { return get(p.server).teams.get(p.getUUID()); }

    // ---------------------------------------------------------------- hiring

    /** The rank a player may hire at: their own, or one above for the bold. */
    static GateRank own(ServerPlayer p) {
        GateRank r = GateRank.byName(AssociationService.rank(p).name());
        return r == null ? GateRank.E : r;
    }

    static boolean hire(ServerPlayer p, GateRank rank, int heads, boolean free, @Nullable Boolean traitors) {
        HiredTeams all = get(p.server);
        long fee = HireRules.fee(rank, heads);
        if (all.teams.containsKey(p.getUUID()) || !free && !WalletService.charge(p, fee)) return false;
        RandomSource r = p.getRandom();
        int before = all.hired.merge(p.getUUID(), 1, Integer::sum) - 1;
        Team t = new Team();
        t.rank = rank;
        t.fee = fee;
        t.until = p.server.overworld().getGameTime() + HireRules.CONTRACT_TICKS;
        t.traitors = traitors != null ? traitors : before > 0 && rank.ordinal() >= HireRules.TRAITOR_RANK.ordinal() && r.nextFloat() < HireRules.TRAITOR_CHANCE;
        List<String> names = new ArrayList<>(List.of(NAMES));
        HiredRole[] roles = heads >= 4 ? HiredRole.values() : r.nextBoolean() ? new HiredRole[]{HiredRole.TANK, HiredRole.HEALER} : new HiredRole[]{HiredRole.TANK, HiredRole.STRIKER};
        for (HiredRole role : roles) {
            Member m = new Member();
            m.role = role;
            m.name = names.remove(r.nextInt(names.size()));
            m.skin = r.nextInt(SKINS);
            t.members.add(m);
        }
        all.teams.put(p.getUUID(), t);
        all.setDirty();
        notice(p, "hired", t.members.size(), rank.name());
        return true;
    }

    /** Ends the contract; {@code how} names the line they leave with. */
    static void dismiss(ServerPlayer p, @Nullable String how) {
        HiredTeams all = get(p.server);
        Team t = all.teams.remove(p.getUUID());
        if (t == null) return;
        for (Member m : t.members) away(m);
        all.setDirty();
        if (how != null) notice(p, how);
    }

    private static void away(Member m) {
        if (m.body != null && !m.body.isRemoved()) {
            m.health = m.body.getHealth() / m.body.getMaxHealth();
            m.body.vanish();
        }
        m.body = null;
    }

    private static void notice(ServerPlayer p, String key, Object... args) {
        Component body = Component.translatable("hired.projectzero.notice." + key, args).withStyle(ChatFormatting.WHITE);
        SystemNotices.system(p, NoticeType.QUEST, Component.translatable("notice.projectzero.hired"), body, body);
    }

    private static void speak(ServerPlayer p, Member m, String key) {
        p.sendSystemMessage(Component.literal(m.name + ": ").withStyle(ChatFormatting.YELLOW).append(Component.translatable("hired.projectzero.say." + key).withStyle(ChatFormatting.WHITE)));
    }

    // ---------------------------------------------------------------- the clock

    /** Once a second for every player with a team. */
    static void second(ServerPlayer p) {
        Team t = team(p);
        if (t == null) return;
        if (t.members.stream().noneMatch(m -> m.alive)) { dismiss(p, "lost"); return; }
        if (!p.isAlive() || p.isSpectator()) return;
        boolean open = Continent.isContinent(p.level());
        if (t.cleared) {
            t.after++;
            if (t.traitors && t.after == HireRules.TURN_SECONDS && !open) { turn(p, t); return; }
            work(p, t);
            if (open && ++t.out >= 6) { dismiss(p, "done"); return; }
        } else if (p.server.overworld().getGameTime() > t.until) { dismiss(p, "over"); return; }
        if (!follows(p)) {
            for (Member m : t.members) away(m);
            return;
        }
        for (Member m : t.members) {
            if (!m.alive) continue;
            HiredHunterEntity b = m.body;
            if (b != null && !b.isRemoved() && b.level() == p.level() && b.distanceTo(p) < HireRules.FOLLOW_TELEPORT) {
                m.health = b.getHealth() / b.getMaxHealth();
                // they get their breath back when nothing is going on
                if (b.getHealth() < b.getMaxHealth() && b.tickCount - b.getLastHurtByMobTimestamp() > 200) b.heal(b.getMaxHealth() * 0.02F);
                continue;
            }
            away(m);
            m.body = arrive(p, m, t.rank);
        }
    }

    /** They come along everywhere a gate can lead, but not into a trial or a hidden hall: those want one name only. */
    private static boolean follows(ServerPlayer p) {
        if (Continent.isContinent(p.level()) || p.level().dimension().equals(RedGateService.RED_GATE)) return true;
        if (!p.level().dimension().equals(GateService.DUNGEON)) return false;
        var rec = DungeonSavedData.get(p.serverLevel()).record(p.getPersistentData().getInt(GateService.ACTIVE_SLOT_KEY));
        return rec != null && !rec.proving && !rec.scriptedKneelingCourt && HiddenDungeonSavedData.get(p.serverLevel()).findContaining(p.blockPosition()) == null;
    }

    private static @Nullable HiredHunterEntity arrive(ServerPlayer p, Member m, GateRank rank) {
        ServerLevel level = p.serverLevel();
        HiredHunterEntity h = ModSystemContent.HIRED_HUNTER.get().create(level);
        if (h == null) return null;
        h.hire(p, m, rank);
        Vec3 at = p.onGround() ? p.position() : null;
        for (int i = 0; i < 14; i++) {
            double a = Math.toRadians(p.getYRot() + 90) + Math.PI + (level.random.nextDouble() - 0.5) * 2.6, far = 1.6 + level.random.nextDouble() * 2.4;
            BlockPos.MutableBlockPos q = BlockPos.containing(p.getX() + Math.cos(a) * far, p.getY() + 2, p.getZ() + Math.sin(a) * far).mutable();
            for (int d = 0; d < 5 && level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty(); d++) q.move(0, -1, 0);
            Vec3 spot = new Vec3(q.getX() + 0.5, q.getY(), q.getZ() + 0.5);
            if (level.getBlockState(q.below()).getCollisionShape(level, q.below()).isEmpty() || !level.noCollision(h, h.getDimensions(h.getPose()).makeBoundingBox(spot))) continue;
            at = spot;
            break;
        }
        if (at == null) return null;                                        // whoever pays is in the air: wait for them to land
        h.moveTo(at.x, at.y, at.z, p.getYRot(), 0);
        h.yBodyRot = h.yHeadRot = p.getYRot();
        level.addFreshEntity(h);
        return h;
    }

    // ---------------------------------------------------------------- after the boss

    /** A gate's boss has fallen in this dungeon. */
    static void bossFell(ServerLevel level, LivingEntity boss) {
        if (!level.dimension().equals(GateService.DUNGEON)) return;
        int slot = boss.getPersistentData().getInt(GateDungeonArena.DUNGEON_SLOT_KEY);
        for (ServerPlayer p : List.copyOf(level.players())) {
            Team t = team(p);
            if (t == null || t.cleared || p.getPersistentData().getInt(GateService.ACTIVE_SLOT_KEY) != slot || !follows(p)) continue;
            t.cleared = true;
            t.after = 0;
            t.where = boss.position();
            get(p.server).setDirty();
            Member first = t.members.stream().filter(m -> m.alive).findFirst().orElse(null);
            if (first != null) speak(p, first, t.traitors ? "quiet" : "dig");
        }
    }

    private static void work(ServerPlayer p, Team t) {
        boolean on = !t.traitors && t.after > 2 && t.after <= HireRules.WORK_SECONDS + 2 && p.level().dimension().equals(GateService.DUNGEON);
        for (Member m : t.members) if (m.body != null) m.body.work(on);
        if (!on) return;
        if ((t.after - 2) % HireRules.FIND_EVERY == 0) {
            for (Member m : t.members) {
                if (!m.alive || m.body == null || m.body.isRemoved()) continue;
                ItemEntity find = new ItemEntity(p.serverLevel(), m.body.getX(), m.body.getY() + 0.8, m.body.getZ(), new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), HireRules.shards(t.rank)));
                Vec3 to = p.position().subtract(m.body.position());
                if (to.length() > 0.5) find.setDeltaMovement(to.normalize().scale(Math.min(0.55, to.length() * 0.06)).add(0, 0.3, 0));
                find.setDefaultPickUpDelay();
                p.serverLevel().addFreshEntity(find);
            }
        }
        if (t.after == HireRules.WORK_SECONDS + 2) t.members.stream().filter(m -> m.alive).findFirst().ifPresent(m -> speak(p, m, "dug"));
    }

    /** Coats open, and there is ash on every one of them. */
    private static void turn(ServerPlayer p, Team t) {
        List<Mob> foes = new ArrayList<>();
        Member first = null;
        for (Member m : t.members) {
            if (!m.alive || m.body == null || m.body.isRemoved()) continue;
            Mob rogue = SuddenQuests.rogue(p.serverLevel(), t.rank, m.body.position());
            if (rogue == null) continue;
            if (first == null) first = m;
            rogue.setCustomName(Component.literal("[AH] ").withStyle(ChatFormatting.RED).append(Component.literal(m.name).withStyle(ChatFormatting.WHITE)));
            rogue.setYRot(m.body.getYRot());
            rogue.setTarget(p);
            away(m);
            p.serverLevel().addFreshEntity(rogue);
            foes.add(rogue);
        }
        dismiss(p, null);
        if (first == null) return;
        speak(p, first, "turn");
        // whoever survives this takes the purse back, and half as much again
        SuddenQuests.betrayed(p, t.rank, foes, t.fee * 3 / 2);
    }

    static void fell(HiredHunterEntity h) {
        ServerPlayer p = h.employer();
        Team t = p == null ? null : team(p);
        if (t == null) return;
        for (Member m : t.members) {
            if (m.body != h) continue;
            m.alive = false;
            m.body = null;
            get(p.server).setDirty();
            notice(p, "fell", m.name);
        }
    }

    static Component talk(ServerPlayer p, HiredHunterEntity h) {
        Team t = team(p);
        if (t == null) return Component.translatable("hired.projectzero.line.taken");
        // the only warning there is: honest hunters talk about the gate, the others about the purse
        String pick = t.traitors && p.getRandom().nextInt(3) > 0 ? "odd." + p.getRandom().nextInt(3) : h.getHealth() < h.getMaxHealth() * 0.5 ? "hurt" : "fine." + p.getRandom().nextInt(4);
        return Component.translatable("hired.projectzero.line." + pick);
    }

    static void left(ServerPlayer p) {
        Team t = team(p);
        if (t != null) for (Member m : t.members) away(m);
    }

    static String describe(ServerPlayer p) {
        Team t = team(p);
        if (t == null) return "no team, " + get(p.server).hired.getOrDefault(p.getUUID(), 0) + " hired so far";
        StringBuilder s = new StringBuilder("rank " + t.rank + (t.traitors ? ", traitors" : ", honest") + (t.cleared ? ", boss down " + t.after + " s" : ""));
        for (Member m : t.members) s.append("; ").append(m.role.id).append(' ').append(m.name).append(m.alive ? " " + Math.round(m.health * 100) + "%" + (m.body == null ? " away" : " here") : " dead");
        return s.toString();
    }

    // ---------------------------------------------------------------- saving

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        teams.forEach((id, t) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Owner", id);
            c.putString("Rank", t.rank.name());
            c.putLong("Until", t.until);
            c.putLong("Fee", t.fee);
            c.putBoolean("Traitors", t.traitors);
            c.putBoolean("Cleared", t.cleared);
            ListTag ms = new ListTag();
            for (Member m : t.members) {
                CompoundTag mt = new CompoundTag();
                mt.putInt("Role", m.role.ordinal());
                mt.putString("Name", m.name);
                mt.putInt("Skin", m.skin);
                mt.putFloat("Health", m.health);
                mt.putBoolean("Alive", m.alive);
                ms.add(mt);
            }
            c.put("Members", ms);
            list.add(c);
        });
        tag.put("Teams", list);
        ListTag counts = new ListTag();
        hired.forEach((id, n) -> {
            CompoundTag c = new CompoundTag();
            c.putUUID("Owner", id);
            c.putInt("Count", n);
            counts.add(c);
        });
        tag.put("Hired", counts);
        return tag;
    }

    private static HiredTeams load(CompoundTag tag, HolderLookup.Provider registries) {
        HiredTeams all = new HiredTeams();
        for (Tag x : tag.getList("Teams", Tag.TAG_COMPOUND)) {
            CompoundTag c = (CompoundTag) x;
            Team t = new Team();
            GateRank r = GateRank.byName(c.getString("Rank"));
            t.rank = r == null ? GateRank.E : r;
            t.until = c.getLong("Until");
            t.fee = c.getLong("Fee");
            t.traitors = c.getBoolean("Traitors");
            t.cleared = c.getBoolean("Cleared");
            for (Tag y : c.getList("Members", Tag.TAG_COMPOUND)) {
                CompoundTag mt = (CompoundTag) y;
                Member m = new Member();
                m.role = HiredRole.byOrdinal(mt.getInt("Role"));
                m.name = mt.getString("Name");
                m.skin = mt.getInt("Skin");
                m.health = mt.getFloat("Health");
                m.alive = mt.getBoolean("Alive");
                t.members.add(m);
            }
            all.teams.put(c.getUUID("Owner"), t);
        }
        for (Tag x : tag.getList("Hired", Tag.TAG_COMPOUND)) all.hired.put(((CompoundTag) x).getUUID("Owner"), ((CompoundTag) x).getInt("Count"));
        return all;
    }
}
