package com.projectzero.guilds;

import com.projectzero.npc.dialogue.DialogueOption;
import com.projectzero.npc.dialogue.DialogueOption.OptionKind;
import com.projectzero.npc.dialogue.DialogueService;
import com.projectzero.npc.dialogue.DialogueSpeaker;
import com.projectzero.npc.dialogue.DialogueView;
import net.minecraft.ChatFormatting;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * {@code StoryHunterEntity}-style NPC member of a data-driven NPC guild (DESIGN-DOCUMENT.md §23d).
 * Appears in Hunter Association lounges (and scripted red-gate camps) wearing their guild tag and
 * using the standard {@link DialogueSpeaker} system.
 * TODO(claude-art): dedicated NPC guild coats / insignia skins (reuses StoryHunterRenderer skins for now).
 */
public class NpcGuildMemberEntity extends PathfinderMob implements DialogueSpeaker {
    private static final EntityDataAccessor<Integer> DATA_SKIN =
            SynchedEntityData.defineId(NpcGuildMemberEntity.class, EntityDataSerializers.INT);

    private String npcGuildId = "lantern_wardens";
    private String memberName = "Guild Hunter";
    private String customStoryId = "";
    private boolean wounded = false;

    public NpcGuildMemberEntity(EntityType<? extends PathfinderMob> type, Level level) {
        super(type, level);
        this.setPersistenceRequired();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return PathfinderMob.createMobAttributes()
                .add(Attributes.MAX_HEALTH, 28.0)
                .add(Attributes.MOVEMENT_SPEED, 0.25)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0);
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SKIN, 0);
    }

    public int skinIndex() {
        return entityData.get(DATA_SKIN);
    }

    public String npcGuildId() {
        return npcGuildId;
    }

    public String memberName() {
        return memberName;
    }

    public void configure(String npcGuildId, String memberName, int skinIndex, @Nullable String storyId) {
        this.npcGuildId = npcGuildId == null ? "lantern_wardens" : npcGuildId;
        this.memberName = memberName == null || memberName.isBlank() ? "Guild Hunter" : memberName;
        this.entityData.set(DATA_SKIN, Math.floorMod(skinIndex, 4));
        this.customStoryId = storyId == null ? "" : storyId;
        refreshOverheadName();
    }

    public void setWounded(boolean wounded) {
        this.wounded = wounded;
    }

    private void refreshOverheadName() {
        NpcGuildDefinition def = NpcGuildRegistry.byId(npcGuildId);
        String tag = def != null ? def.tag() : "PZ";
        ChatFormatting tagColor = def != null ? switch (def.temperament()) {
            case HONEST -> ChatFormatting.AQUA;
            case RUTHLESS -> ChatFormatting.GOLD;
            case ROGUE -> ChatFormatting.RED;
        } : ChatFormatting.GRAY;
        setCustomName(Component.literal("[" + tag + "] ").withStyle(tagColor)
                .append(Component.literal(memberName).withStyle(ChatFormatting.WHITE)));
        setCustomNameVisible(true);
    }

    @Override
    protected void registerGoals() {
        this.goalSelector.addGoal(0, new FloatGoal(this));
        this.goalSelector.addGoal(2, new LookAtPlayerGoal(this, Player.class, 8.0F));
        this.goalSelector.addGoal(3, new RandomLookAroundGoal(this));
    }

    @Override
    public boolean isPushable() { return false; }

    @Override
    public boolean removeWhenFarAway(double dist) { return false; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return super.hurt(source, amount);
        }
        if (source.getEntity() instanceof Player p && p.getAbilities().instabuild) {
            return super.hurt(source, amount);
        }
        return false;
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
        if (!level().isClientSide() && player instanceof ServerPlayer sp) {
            DialogueService.open(this, sp);
        }
        return InteractionResult.sidedSuccess(level().isClientSide());
    }

    @Override
    public @Nullable String storyId() {
        return customStoryId.isEmpty() ? "npc_guild_" + npcGuildId : customStoryId;
    }

    @Override
    public @Nullable String factionId() {
        return npcGuildId;
    }

    @Override
    public DialogueView open(ServerPlayer player) {
        NpcGuildDefinition def = NpcGuildRegistry.byId(npcGuildId);
        String subtitle = def != null
                ? "[" + def.tag() + "] " + def.name() + " · " + def.rank().name() + "-Rank Guild"
                : "Guild Hunter";
        Component greeting;
        if (wounded) {
            // TODO(claude-text): polish wounded trapped Lantern Warden camp dialogue.
            greeting = Component.translatable("dialogue.projectzero.npc_guild.trapped_warden");
        } else if (def != null && !def.loungeLines().isEmpty()) {
            String key = def.loungeLines().get(Math.floorMod(player.tickCount / 40 + getId(), def.loungeLines().size()));
            greeting = Component.translatable(key);
        } else {
            greeting = Component.translatable("dialogue.projectzero.npc_guild.generic");
        }
        List<DialogueOption> opts = List.of(
                new DialogueOption("about_guild", Component.translatable("dialogue.projectzero.npc_guild.choice.about"), OptionKind.TALK),
                new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE)
        );
        return new DialogueView(getId(), Component.literal(memberName), Component.literal(subtitle), greeting, opts);
    }

    @Override
    public @Nullable DialogueView choose(ServerPlayer player, String optionId) {
        if ("bye".equals(optionId)) return null;
        if ("about_guild".equals(optionId)) {
            NpcGuildDefinition def = NpcGuildRegistry.byId(npcGuildId);
            String desc = def != null
                    ? def.name() + " ([" + def.tag() + "], " + def.rank().name() + "-rank, led by "
                    + def.masterNpc() + " out of " + def.homeCity() + ")."
                    : "Just another outfit trying to outlive the gates.";
            return new DialogueView(
                    getId(),
                    Component.literal(memberName),
                    Component.literal(def != null ? def.name() : "Guild Hunter"),
                    Component.literal(desc),
                    List.of(new DialogueOption("bye", Component.translatable("dialogue.projectzero.choice.goodbye"), OptionKind.LEAVE))
            );
        }
        return null;
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putString("NpcGuildId", npcGuildId);
        tag.putString("MemberName", memberName);
        tag.putInt("Skin", skinIndex());
        if (!customStoryId.isEmpty()) tag.putString("StoryId", customStoryId);
        if (wounded) tag.putBoolean("Wounded", true);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        this.npcGuildId = tag.contains("NpcGuildId") ? tag.getString("NpcGuildId") : "lantern_wardens";
        this.memberName = tag.contains("MemberName") ? tag.getString("MemberName") : "Guild Hunter";
        this.entityData.set(DATA_SKIN, Math.floorMod(tag.getInt("Skin"), 4));
        this.customStoryId = tag.getString("StoryId");
        this.wounded = tag.getBoolean("Wounded");
        refreshOverheadName();
    }
}
