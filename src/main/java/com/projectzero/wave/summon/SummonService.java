package com.projectzero.wave.summon;

import com.projectzero.companions.CompanionEntry;
import com.projectzero.companions.CompanionKind;
import com.projectzero.companions.CompanionService;
import com.projectzero.jobs.Job;
import com.projectzero.jobs.JobService;
import com.projectzero.skills.PlayerSkills;
import com.projectzero.skills.SkillService;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Summon contracts and calling. A contract adds the summon to the player's companion roster (so it levels, takes
 * stat points and gear like any companion). The Summoner's Sigil calls one summon at a time for mana; using it
 * again swaps to the next summon, sneak-use dismisses. A summon that falls rests for {@link #FALLEN_COOLDOWN}.
 */
public final class SummonService {
    private SummonService() {}

    private static final String KEY = "projectzero_wave:summons";
    public static final int FALLEN_COOLDOWN = 20 * 60;
    public static final int CALL_COOLDOWN = 20;

    /** Only summoner jobs (the ones that keep companions) can bind contracts. */
    public static boolean canSummon(ServerPlayer player) {
        Job job = JobService.currentJob(player);
        if (job != null && job.companions()) return true;
        return job != null && job.id() != null && job.id().getPath().equals("gravewarden");
    }

    public static List<CompanionEntry> summons(ServerPlayer player) {
        List<CompanionEntry> out = new ArrayList<>();
        for (CompanionEntry e : CompanionService.get(player).entries()) {
            if (e.kind() == CompanionKind.SUMMON && SummonSpecies.byEntity(e.entityType()) != null) out.add(e);
        }
        out.sort((a, b) -> a.id().compareTo(b.id()));
        return out;
    }

    public static @Nullable CompanionEntry entryFor(ServerPlayer player, SummonSpecies species) {
        for (CompanionEntry e : summons(player)) if (e.entityType().equals(species.entityId())) return e;
        return null;
    }

    /** Binds a contract. Returns true if the contract was used up. */
    public static boolean bindContract(ServerPlayer player, SummonSpecies species) {
        if (!canSummon(player)) {
            system(player, Component.literal("Only a summoner can bind this contract.").withStyle(ChatFormatting.RED));
            return false;
        }
        if (entryFor(player, species) != null) {
            system(player, Component.literal("You already hold a bond with this summon.").withStyle(ChatFormatting.GRAY));
            return false;
        }
        CompanionService.add(player, CompanionKind.SUMMON, species.entityId(), species.forms[0]);
        MutableComponent grade = Component.literal("[" + species.gradeLabel(1) + "] ").withStyle(species.gradeColor(1));
        system(player, Component.literal("Contract bound: ").withStyle(ChatFormatting.WHITE).append(grade)
                .append(Component.literal(species.forms[0]).withStyle(ChatFormatting.AQUA)));
        if (species.grade == SummonGrade.OFF_SCALE) {
            system(player, Component.literal("Grade measurement error. Reading again at form II.")
                    .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.ITALIC));
        }
        player.level().playSound(null, player.blockPosition(), SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.PLAYERS, 1.0F, 0.7F);
        return true;
    }

    /** Sigil use: call (or swap to) the next summon; sneaking dismisses the one out. */
    public static void useSigil(ServerPlayer player, boolean sneaking) {
        AbstractSummon live = live(player);
        if (sneaking) {
            if (live != null) {
                live.dismiss();
                setActive(player, null);
            }
            return;
        }
        List<CompanionEntry> roster = summons(player);
        if (roster.isEmpty()) {
            system(player, Component.literal("No summon contracts bound.").withStyle(ChatFormatting.GRAY));
            return;
        }
        CompoundTag data = data(player);
        long now = player.level().getGameTime();
        if (now < data.getLong("NextCall")) return;
        int start = live == null ? data.getInt("Selected") : data.getInt("Selected") + 1;
        CompanionEntry pick = null;
        for (int i = 0; i < roster.size(); i++) {
            CompanionEntry e = roster.get(Math.floorMod(start + i, roster.size()));
            if (live != null && e.id().equals(live.entryId())) continue;
            if (now < data.getLong("Rest_" + e.id())) continue;
            pick = e;
            data.putInt("Selected", Math.floorMod(start + i, roster.size()));
            break;
        }
        if (pick == null) {
            system(player, Component.literal("Your summons are resting.").withStyle(ChatFormatting.GRAY));
            return;
        }
        SummonSpecies sp = SummonSpecies.byEntity(pick.entityType());
        int cost = sp.manaCost();
        PlayerSkills skills = SkillService.get(player);
        if (skills.currentMana() < cost) {
            system(player, Component.literal("Not enough mana (" + cost + ").").withStyle(ChatFormatting.RED));
            return;
        }
        Entity made = sp.entityType().create(player.level());
        if (!(made instanceof AbstractSummon summon)) return;
        SkillService.setMana(player, skills.rawMana() - cost);
        if (live != null) live.dismiss();
        Vec3 at = player.position().add(player.getLookAngle().multiply(1.6, 0, 1.6));
        summon.moveTo(at.x, player.getY(), at.z, player.getYRot() + 180.0F, 0.0F);
        summon.finalizeSpawn((ServerLevel) player.level(), player.level().getCurrentDifficultyAt(summon.blockPosition()),
                MobSpawnType.MOB_SUMMONED, null);
        summon.bind(player, pick);
        player.level().addFreshEntity(summon);
        CompanionService.markSpawned(player, pick, summon, true);
        setActive(player, summon.getUUID());
        data = data(player);
        data.putLong("NextCall", now + CALL_COOLDOWN);
        save(player, data);
        player.level().playSound(null, summon.blockPosition(), SoundEvents.EVOKER_PREPARE_SUMMON, SoundSource.PLAYERS, 0.8F, 1.3F);
        int form = SummonSpecies.formFor(pick.level());
        player.displayClientMessage(Component.literal("[" + sp.gradeLabel(form) + "] ").withStyle(sp.gradeColor(form))
                .append(Component.literal(sp.forms[form - 1]).withStyle(ChatFormatting.WHITE)), true);
    }

    public static void onSummonFell(ServerPlayer owner, UUID entryId, SummonSpecies species) {
        CompoundTag data = data(owner);
        data.putLong("Rest_" + entryId, owner.level().getGameTime() + FALLEN_COOLDOWN);
        save(owner, data);
        system(owner, Component.literal(species.forms[0] + " fell and returns to the sigil to rest (60 s).")
                .withStyle(ChatFormatting.GRAY));
    }

    /** Form refresh while out, so a level-up shows at once. */
    public static void refreshForm(ServerPlayer owner, AbstractSummon summon) {
        if (summon.entryId() == null) return;
        CompanionEntry e = CompanionService.get(owner).get(summon.entryId());
        if (e == null) {
            summon.dismiss();
            return;
        }
        int form = SummonSpecies.formFor(e.level());
        if (form != summon.waveForm()) {
            summon.bind(owner, e);
            SummonSpecies sp = summon.species();
            system(owner, Component.literal("Your summon evolved: ").withStyle(ChatFormatting.WHITE)
                    .append(Component.literal("[" + sp.gradeLabel(form) + "] " + sp.forms[form - 1]).withStyle(sp.gradeColor(form))));
        }
    }

    public static @Nullable AbstractSummon live(ServerPlayer player) {
        CompoundTag data = data(player);
        if (!data.hasUUID("Active")) return null;
        Entity e = ((ServerLevel) player.level()).getEntity(data.getUUID("Active"));
        return e instanceof AbstractSummon s && s.isAlive() ? s : null;
    }

    private static void setActive(ServerPlayer player, @Nullable UUID id) {
        CompoundTag data = data(player);
        if (id == null) data.remove("Active");
        else data.putUUID("Active", id);
        save(player, data);
    }

    private static CompoundTag data(ServerPlayer player) {
        return player.getPersistentData().getCompound(KEY);
    }

    private static void save(ServerPlayer player, CompoundTag data) {
        player.getPersistentData().put(KEY, data);
    }

    private static void system(ServerPlayer player, Component msg) {
        player.sendSystemMessage(Component.literal("[System] ").withStyle(ChatFormatting.AQUA).append(msg));
    }
}
