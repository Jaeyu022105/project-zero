package com.projectzero.store;

import com.projectzero.ProjectZero;
import com.projectzero.association.AssociationService;
import com.projectzero.awakening.ShardVesselService;
import com.projectzero.equipment.EquipmentRules;
import com.projectzero.equipment.EquipmentService;
import com.projectzero.equipment.PlayerAccessories;
import com.projectzero.fx.Fx;
import com.projectzero.gates.GateRank;
import com.projectzero.gates.keyed.KeyGateService;
import com.projectzero.jobs.JobRarity;
import com.projectzero.leveling.LevelingService;
import com.projectzero.registry.ModItems;
import com.projectzero.skills.Skill;
import com.projectzero.skills.SkillRegistry;
import com.projectzero.skills.SkillService;
import com.projectzero.skills.SkillbookItem;
import com.projectzero.sudden.SuddenKind;
import com.projectzero.sudden.SuddenQuests;
import com.projectzero.ui.NoticeType;
import com.projectzero.ui.SystemNotices;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * The System's two boxes. The Kind Casket looks at what its owner is short of and gives that. The Grim Casket gives what a hunter
 * dreams of, and now and then something that has been waiting inside.
 */
public class CasketItem extends Item {
    public static final int OPEN_TICKS = 32;
    private final boolean grim;

    public CasketItem(boolean grim, Properties properties) {
        super(properties);
        this.grim = grim;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public int getUseDuration(ItemStack stack, LivingEntity user) { return OPEN_TICKS; }
    @Override
    public UseAnim getUseAnimation(ItemStack stack) { return UseAnim.NONE; }

    /** 0 shut, 0.5 ajar, 1 open: which model shows. */
    public static float lid(ItemStack stack, LivingEntity user) {
        if (user == null || !user.isUsingItem() || user.getUseItem() != stack) return 0;
        int t = user.getTicksUsingItem();
        return t < 10 ? 0 : t < 20 ? 0.5F : 1;
    }

    @Override
    public void onUseTick(Level level, LivingEntity user, ItemStack stack, int left) {
        if (!(user instanceof ServerPlayer p)) return;
        int t = OPEN_TICKS - left, rgb = grim ? 0xB03AE0 : 0x6AE0C0;
        if (t == 8 || t == 18) p.level().playSound(null, p.blockPosition(), t == 8 ? SoundEvents.CHAIN_BREAK : SoundEvents.CHEST_OPEN, SoundSource.PLAYERS, 0.7F, grim ? 0.6F : 1.2F);
        if (t < 10) return;
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(0.8)).add(0, -0.35, 0);
        p.serverLevel().sendParticles(Fx.mote(rgb, 0.8F), at.x, at.y, at.z, 2, 0.1, 0.05, 0.1, 0.06);
    }

    @Override
    public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user) {
        if (!(user instanceof ServerPlayer p)) return stack;
        stack.consume(1, p);
        Vec3 at = p.getEyePosition().add(p.getLookAngle().scale(0.9)).add(0, -0.3, 0);
        p.serverLevel().sendParticles(Fx.shard(grim ? 0xB03AE0 : 0x6AE0C0, 1.1F), at.x, at.y, at.z, 26, 0.12, 0.12, 0.12, 0.16);
        p.level().playSound(null, p.blockPosition(), grim ? SoundEvents.WARDEN_HEARTBEAT : SoundEvents.PLAYER_LEVELUP, SoundSource.PLAYERS, 0.9F, grim ? 0.8F : 1.6F);
        if (grim) wanted(p);
        else needed(p);
        return stack;
    }

    private static GateRank rank(ServerPlayer p) {
        GateRank r = GateRank.byName(AssociationService.rank(p).name());
        return r == null ? GateRank.E : r;
    }

    // ---------------------------------------------------------------- what is needed

    private static void needed(ServerPlayer p) {
        int potions = 0, food = 0;
        double worn = 0;
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.is(Items.POTION)) potions += s.getCount();
            if (s.has(net.minecraft.core.component.DataComponents.FOOD)) food += s.getCount();
            if (s.isDamageableItem()) worn = Math.max(worn, s.getDamageValue() / (double) s.getMaxDamage());
        }
        List<Runnable> gifts = new ArrayList<>();
        if (worn > 0.6) gifts.add(() -> mend(p));
        if (food < 6) gifts.add(() -> SuddenQuests.give(p, new ItemStack(Items.GOLDEN_CARROT, 16)));
        if (potions < 2) gifts.add(() -> SuddenQuests.give(p, StoreRules.potion(Potions.STRONG_HEALING)));
        PlayerAccessories gear = EquipmentService.get(p);
        for (int i = 0; i < PlayerAccessories.ACTIVE_SLOTS; i++) {
            if (!gear.get(i).isEmpty()) continue;
            var slot = PlayerAccessories.SLOT_LAYOUT[i];
            gifts.add(() -> SuddenQuests.give(p, EquipmentRules.rollItem(p.getRandom(), slot, p.getRandom().nextInt(4) == 0 ? JobRarity.RARE : JobRarity.UNCOMMON, rank(p))));
            break;
        }
        // nothing missing: something for the road
        if (gifts.isEmpty()) gifts.add(p.getRandom().nextInt(3) == 0 ? () -> SuddenQuests.give(p, KeyGateService.key(rank(p)))
                : () -> SuddenQuests.give(p, new ItemStack(ModItems.MANA_CRYSTAL_SHARD.get(), 6 + rank(p).ordinal() * 3)));
        gifts.get(p.getRandom().nextInt(gifts.size())).run();
    }

    private static void mend(ServerPlayer p) {
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack s = p.getInventory().getItem(i);
            if (s.isDamageableItem()) s.setDamageValue(0);
        }
        Component body = Component.translatable("message.projectzero.casket.mended");
        SystemNotices.system(p, NoticeType.ITEM, Component.translatable("notice.projectzero.system_gift"), body, body);
        p.playNotifySound(SoundEvents.ANVIL_USE, SoundSource.PLAYERS, 0.5F, 1.3F);
    }

    // ---------------------------------------------------------------- what is wanted

    private static void wanted(ServerPlayer p) {
        int roll = p.getRandom().nextInt(100);
        if (roll < 12) {
            // it was not empty: beat what comes out and the System pays for it like for any Sudden Quest
            if (SuddenQuests.start(p, SuddenKind.AMBUSH)) {
                p.displayClientMessage(Component.translatable("message.projectzero.casket.waiting").withStyle(ChatFormatting.DARK_PURPLE), true);
                SuddenQuests.give(p, KeyGateService.key(rank(p)));
                return;
            }
            roll = 40;
        }
        if (roll < 36) SuddenQuests.give(p, KeyGateService.key(rank(p).next()));
        else if (roll < 60) SuddenQuests.give(p, EquipmentRules.rollItem(p.getRandom(), EquipmentRules.randomDroppableSlot(p.getRandom()), p.getRandom().nextInt(4) == 0 ? JobRarity.LEGENDARY : JobRarity.EPIC, rank(p)));
        else if (roll < 78) SuddenQuests.give(p, book(p));
        else if (roll < 90) {
            LevelingService.grantStatPoints(p, 3);
            Component body = Component.translatable("message.projectzero.casket.points", 3);
            SystemNotices.system(p, NoticeType.ITEM, Component.translatable("notice.projectzero.system_gift"), body, body);
        } else SuddenQuests.give(p, ShardVesselService.createShardStack(1, 1 + p.getRandom().nextInt(2)));
    }

    /** A skill they do not know yet and any hunter may learn; a shard when they know them all. */
    private static ItemStack book(ServerPlayer p) {
        var known = SkillService.get(p);
        int tier = com.projectzero.magic.MagicLessons.maxTierFor(rank(p));
        List<Skill> open = SkillRegistry.all().stream().filter(s -> com.projectzero.magic.MagicLessons.droppable(s, tier) && !known.hasLearned(s.id())).toList();
        return open.isEmpty() ? ShardVesselService.createShardStack(1, 1) : SkillbookItem.createFor(open.get(p.getRandom().nextInt(open.size())).id());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item." + ProjectZero.MOD_ID + (grim ? ".grim_casket.tip" : ".kind_casket.tip")).withStyle(ChatFormatting.GRAY));
    }
}
