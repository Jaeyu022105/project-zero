package com.projectzero.network;

import com.projectzero.ProjectZero;
import net.minecraft.server.level.ServerPlayer;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;

public final class ModNetwork {
    private ModNetwork() {}

    // 2: SyncJobPacket. 3: VisionOverlayPacket. 4: SyncSkillsPacket + CastSkillPacket.
    // 5: SyncTitlesPacket + CycleTitlePacket. 6: SyncStatBonusesPacket + OpenAccessoriesPacket.
    // 7: SyncWornGearPacket + AssignSkillSlotPacket + SkillVisualPacket.
    // Bump whenever the packet list or a packet's format changes.
    // 8: skill presets (AssignSkillSlotPacket preset field, SwitchPresetPacket, preset sync).
    // 9: SystemNoticePacket.
    // 10: level ceiling sync (PlayerStats.ceilingBroken + SyncJobPacket.noCeiling).
    // 11: waypoint list sync, travel and rename.
    // 12: companion roster sync.
    // 13: companion stat spending and Bond Crystal use; job companion flag.
    // 14: backpack menu-open request.
    // 17: guard / parry timing packets (GuardPacket, ParryFeedbackPacket).
    // 18: Shadow Step afterimage packet (AfterimagePacket).
    // 19: Sealed Zone sync packet (SealedZoneSyncPacket).
    // 20: visited and charted chunk discovery (SyncExplorationPacket).
    // 21: map chart animation ordinal.
    // 22: map reset terrain-cache flag.
    // 23: persistent wallet synchronization.
    // 24: Association desk open/action and license/rank sync. 25: objective updates.
    // 26: Appraiser open/action packets (replaced in 28).
    // 27: NPC dialogue framework packets (OpenDialoguePacket, CloseDialoguePacket, DialogueChoicePacket).
    // 28: Association buy/sell TradeScreen packets (OpenTradePacket, TradeActionPacket).
    // 29: SyncObjectivePacket carries active quest id, progress, and count for live bounty slip reading.
    // 30: SyncSectPacket (Hanging Mist Sect rank, standing, cold-shoulder sync).
    // 31: SyncNotesPacket (Hunter's Notes bestiary sync).
    // 32: PlayerSkills carries skillPoints, skillTiers, and chosenRerollKeeps.
    // 33: SkillProgressPacket (Skills window upgrade/keep buttons); SkillMeta carries keep state.
    // 34: magic casting (CastInputPacket, CastStatePacket, SpellFxPacket, WardPacket, WardStatePacket, TestWandPacket).
    // 35: spell wheel (SpellWheelPacket, SpellWheelDataPacket).
    // 41: wyvern riding controls and rider attacks (WyvernControlPacket, WyvernAttackPacket).
    // 42: OpenRankingPacket (Association Ranking window).
    // 43: WyvernControlPacket carries free-flight roll (and pitch past straight up).
    // 44: SystemNoticePacket golden Weaver flag + SyncStoryPacket (main story quest framework, §24).
    // 45: SyncTownsPacket (Frontier Town markers on world map and minimap, §16a).
    // 46: PlayerJob carries advancedJobId (§5 job advancement).
    // 47: Hidden Dungeon trial judgement window packets (OpenHiddenTrialPacket, HiddenTrialChoicePacket, §9).
    // 48: Faction standing sync (SyncStandingPacket) + optional minStanding on OpenTradePacket (§22i).
    // 49: Guilds (SyncGuildPacket, GuildActionPacket, OpenFoundGuildPacket, OpenRankingPacket guild tab, §23d).
    // 50: Grandmaster Paths & Martial Sum 6th stat (SyncGrandmasterPacket, §22i).
    // 51: Jointed NPC animations & Life Moments (SyncNpcMomentsPacket, §16b).
    // 52: Red gate rules v2 inside clock & hazard sync (SyncRedGateClockPacket, §9).
    // 53: Trains & license check (OpenTrainTicketPacket, BuyTrainTicketPacket, TrainFadePacket, §16f).
    // 54: Souls combat part 1 (MeleeAttackPacket movesets, SyncMoveSetsPacket, SyncStaminaPacket, DodgePacket, OpenDuelRequestPacket, DuelResponsePacket, §26a).
    // 55: Joining guilds & Guild Directory (OpenGuildDirectoryPacket, extended SyncGuildPacket & GuildActionPacket, §26b).
    // 56: The Hunter's Road guide book (SyncGuidePacket, ClaimGuideRewardPacket, §27).
    // 58: Training yard lock-on lesson (TrainingLockOnPacket).
    // 59: Sword Cultivator visuals (SkillVisualPacket kinds SWORD_RIDE, SWORD_ARRAY, §31).
    // 60: MoveSet shield_bash & after_roll + MoveDef leap/shockRingRadius/riposteWindow (§32b).
    // 62: Vending machines (OpenVendingPacket, VendingBuyPacket, §34h).
    // 63: Elevator floor buttons (ElevatorCallPacket) and hot or cold vending offers (§37).
    // 64: BicycleInputPacket (throttle and steering for BicycleEntity, §34h).
    // 65: worn gauntlets mix into weapon combos (MoveSet gauntlet_chain, §26a).
    // 66: Double daggers and weapon mastery (SyncWeaponMasteryPacket, MoveDef hand, MoveSet mastery_moves, §26a).
    // 68: The Umbral Monarch's army (ShadeLookPacket, SyncHostPacket, HostActionPacket, §9g).
    // 69: Weapon arts (MoveSet art, MoveDef hit_ticks, §26a).
    // 70: The Daily Rite (SyncRitePacket, §24c).
    // 71: The Reckoning Ground is a desert of its own (SyncRitePacket without outside, §24c).
    // 72: The people aboard the trains (new entity, synced crew seeds, §16f).
    // 73: Walking about in a moving train and its bell cord (TrainWalkPacket, TrainUsePacket, LineTrainPathPacket keep, §16f).
    // 74: Where a passenger hit what they use aboard: the controls in the cab (TrainUsePacket hit, §16f).
    // 76: The ground rolls away from heavy blows (GroundRipplePacket) and Sense shows creatures (SensedMobsPacket, §40).
    // 78: The moving sea (SeaStatePacket) and ships (ShipInputPacket, §36l).
    // 79: The far view (FarWantPacket, FarTilePacket, FarStalePacket, §43).
    // 80: What passes through the clouds (CloudStirPacket, §44).
    // 81: The far view starts at single blocks (every level one up, §43).
    // 82: Whirlpools (WhirlPacket, §36o).
    // 84: Layers in the far view's tiles, and its landmarks (FarMarksPacket, §43).
    // 86: Several red gate worlds (which world, its size and how far its hazard has come in SyncRedGateClockPacket, §9).
    // 90: The Monarchs' crown window (OpenCrownPacket, CrownActionPacket, §24c).
    // 91: gestures and walking styles (GesturePacket, WalkStylePacket, both ways, §49).
    // 92: The continents: progress, the starting choice and the world chart (SyncContinents-, OpenAwakening-, ChooseStart-, RequestChart- and ContinentChartPacket, §16k).
    private static final int PROTOCOL_VERSION = 92;

    public static final SimpleChannel CHANNEL = ChannelBuilder
            .named(ProjectZero.id("main"))
            .networkProtocolVersion(PROTOCOL_VERSION)
            .simpleChannel();

    public static void register() {
        CHANNEL.messageBuilder(SyncContinentsPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncContinentsPacket::encode).decoder(SyncContinentsPacket::decode).consumerMainThread(SyncContinentsPacket::handle).add();
        CHANNEL.messageBuilder(OpenAwakeningPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenAwakeningPacket::encode).decoder(OpenAwakeningPacket::decode).consumerMainThread(OpenAwakeningPacket::handle).add();
        CHANNEL.messageBuilder(ContinentChartPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(ContinentChartPacket::encode).decoder(ContinentChartPacket::decode).consumerMainThread(ContinentChartPacket::handle).add();
        CHANNEL.messageBuilder(ChooseStartPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(ChooseStartPacket::encode).decoder(ChooseStartPacket::decode).consumerMainThread(ChooseStartPacket::handle).add();
        CHANNEL.messageBuilder(RequestChartPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(RequestChartPacket::encode).decoder(RequestChartPacket::decode).consumerMainThread(RequestChartPacket::handle).add();
        CHANNEL.messageBuilder(FarWantPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(FarWantPacket::encode).decoder(FarWantPacket::decode).consumerMainThread(FarWantPacket::handle).add();
        CHANNEL.messageBuilder(FarTilePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(FarTilePacket::encode).decoder(FarTilePacket::decode).consumerMainThread(FarTilePacket::handle).add();
        CHANNEL.messageBuilder(FarStalePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(FarStalePacket::encode).decoder(FarStalePacket::decode).consumerMainThread(FarStalePacket::handle).add();
        CHANNEL.messageBuilder(FarMarksPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(FarMarksPacket::encode).decoder(FarMarksPacket::decode).consumerMainThread(FarMarksPacket::handle).add();
        CHANNEL.messageBuilder(SeaStatePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SeaStatePacket::encode).decoder(SeaStatePacket::decode).consumerMainThread(SeaStatePacket::handle).add();
        CHANNEL.messageBuilder(WhirlPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(WhirlPacket::encode).decoder(WhirlPacket::decode).consumerMainThread(WhirlPacket::handle).add();
        CHANNEL.messageBuilder(ShipInputPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(ShipInputPacket::encode).decoder(ShipInputPacket::decode).consumerMainThread(ShipInputPacket::handle).add();
        CHANNEL.messageBuilder(ShadeLookPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(ShadeLookPacket::encode).decoder(ShadeLookPacket::decode).consumerMainThread(ShadeLookPacket::handle).add();
        CHANNEL.messageBuilder(SyncRitePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncRitePacket::encode).decoder(SyncRitePacket::decode).consumerMainThread(SyncRitePacket::handle).add();
        CHANNEL.messageBuilder(SyncHostPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncHostPacket::encode).decoder(SyncHostPacket::decode).consumerMainThread(SyncHostPacket::handle).add();
        CHANNEL.messageBuilder(HostActionPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(HostActionPacket::encode).decoder(HostActionPacket::decode).consumerMainThread(HostActionPacket::handle).add();
        CHANNEL.messageBuilder(OpenAssociationPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenAssociationPacket::encode).decoder(OpenAssociationPacket::decode).consumerMainThread(OpenAssociationPacket::handle).add();
        CHANNEL.messageBuilder(AssociationActionPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(AssociationActionPacket::encode).decoder(AssociationActionPacket::decode).consumerMainThread(AssociationActionPacket::handle).add();
        CHANNEL.messageBuilder(OpenTradePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenTradePacket::encode).decoder(OpenTradePacket::decode).consumerMainThread(OpenTradePacket::handle).add();
        CHANNEL.messageBuilder(OpenRankingPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenRankingPacket::encode).decoder(OpenRankingPacket::decode).consumerMainThread(OpenRankingPacket::handle).add();
        CHANNEL.messageBuilder(TradeActionPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(TradeActionPacket::encode).decoder(TradeActionPacket::decode).consumerMainThread(TradeActionPacket::handle).add();
        CHANNEL.messageBuilder(OpenDialoguePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenDialoguePacket::encode).decoder(OpenDialoguePacket::decode).consumerMainThread(OpenDialoguePacket::handle).add();
        CHANNEL.messageBuilder(CloseDialoguePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(CloseDialoguePacket::encode).decoder(CloseDialoguePacket::decode).consumerMainThread(CloseDialoguePacket::handle).add();
        CHANNEL.messageBuilder(DialogueChoicePacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(DialogueChoicePacket::encode).decoder(DialogueChoicePacket::decode).consumerMainThread(DialogueChoicePacket::handle).add();
        CHANNEL.messageBuilder(SyncAssociationPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncAssociationPacket::encode).decoder(SyncAssociationPacket::decode).consumerMainThread(SyncAssociationPacket::handle).add();
        CHANNEL.messageBuilder(SyncSectPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncSectPacket::encode).decoder(SyncSectPacket::decode).consumerMainThread(SyncSectPacket::handle).add();
        CHANNEL.messageBuilder(SyncGrandmasterPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncGrandmasterPacket::encode).decoder(SyncGrandmasterPacket::decode).consumerMainThread(SyncGrandmasterPacket::handle).add();
        CHANNEL.messageBuilder(SyncWeaponMasteryPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncWeaponMasteryPacket::encode).decoder(SyncWeaponMasteryPacket::decode).consumerMainThread(SyncWeaponMasteryPacket::handle).add();
        CHANNEL.messageBuilder(SyncStandingPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncStandingPacket::encode).decoder(SyncStandingPacket::decode).consumerMainThread(SyncStandingPacket::handle).add();
        CHANNEL.messageBuilder(SyncGuildPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncGuildPacket::encode).decoder(SyncGuildPacket::decode).consumerMainThread(SyncGuildPacket::handle).add();
        CHANNEL.messageBuilder(GuildActionPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(GuildActionPacket::encode).decoder(GuildActionPacket::decode).consumerMainThread(GuildActionPacket::handle).add();
        CHANNEL.messageBuilder(OpenFoundGuildPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenFoundGuildPacket::encode).decoder(OpenFoundGuildPacket::decode).consumerMainThread(OpenFoundGuildPacket::handle).add();
        CHANNEL.messageBuilder(OpenGuildDirectoryPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(OpenGuildDirectoryPacket::encode).decoder(OpenGuildDirectoryPacket::decode).consumerMainThread(OpenGuildDirectoryPacket::handle).add();
        CHANNEL.messageBuilder(SyncNotesPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncNotesPacket::encode).decoder(SyncNotesPacket::decode).consumerMainThread(SyncNotesPacket::handle).add();
        CHANNEL.messageBuilder(SyncObjectivePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncObjectivePacket::encode).decoder(SyncObjectivePacket::decode).consumerMainThread(SyncObjectivePacket::handle).add();
        CHANNEL.messageBuilder(SyncStoryPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncStoryPacket::encode).decoder(SyncStoryPacket::decode).consumerMainThread(SyncStoryPacket::handle).add();
        CHANNEL.messageBuilder(SyncTownsPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SyncTownsPacket::encode).decoder(SyncTownsPacket::decode).consumerMainThread(SyncTownsPacket::handle).add();
        CHANNEL.messageBuilder(SyncStatsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStatsPacket::encode)
                .decoder(SyncStatsPacket::decode)
                .consumerMainThread(SyncStatsPacket::handle)
                .add();

        CHANNEL.messageBuilder(AllocateStatPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AllocateStatPacket::encode)
                .decoder(AllocateStatPacket::decode)
                .consumerMainThread(AllocateStatPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncJobPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncJobPacket::encode)
                .decoder(SyncJobPacket::decode)
                .consumerMainThread(SyncJobPacket::handle)
                .add();

        CHANNEL.messageBuilder(VisionOverlayPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(VisionOverlayPacket::encode)
                .decoder(VisionOverlayPacket::decode)
                .consumerMainThread(VisionOverlayPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncSkillsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncSkillsPacket::encode)
                .decoder(SyncSkillsPacket::decode)
                .consumerMainThread(SyncSkillsPacket::handle)
                .add();

        CHANNEL.messageBuilder(CastSkillPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CastSkillPacket::encode)
                .decoder(CastSkillPacket::decode)
                .consumerMainThread(CastSkillPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncTitlesPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncTitlesPacket::encode)
                .decoder(SyncTitlesPacket::decode)
                .consumerMainThread(SyncTitlesPacket::handle)
                .add();

        CHANNEL.messageBuilder(CycleTitlePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CycleTitlePacket::encode)
                .decoder(CycleTitlePacket::decode)
                .consumerMainThread(CycleTitlePacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncStatBonusesPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStatBonusesPacket::encode)
                .decoder(SyncStatBonusesPacket::decode)
                .consumerMainThread(SyncStatBonusesPacket::handle)
                .add();

        CHANNEL.messageBuilder(OpenAccessoriesPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenAccessoriesPacket::encode)
                .decoder(OpenAccessoriesPacket::decode)
                .consumerMainThread(OpenAccessoriesPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncWornGearPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncWornGearPacket::encode)
                .decoder(SyncWornGearPacket::decode)
                .consumerMainThread(SyncWornGearPacket::handle)
                .add();

        CHANNEL.messageBuilder(SwitchPresetPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SwitchPresetPacket::encode)
                .decoder(SwitchPresetPacket::decode)
                .consumerMainThread(SwitchPresetPacket::handle)
                .add();
        CHANNEL.messageBuilder(AssignSkillSlotPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(AssignSkillSlotPacket::encode)
                .decoder(AssignSkillSlotPacket::decode)
                .consumerMainThread(AssignSkillSlotPacket::handle)
                .add();

        CHANNEL.messageBuilder(SkillProgressPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SkillProgressPacket::encode)
                .decoder(SkillProgressPacket::decode)
                .consumerMainThread(SkillProgressPacket::handle)
                .add();

        CHANNEL.messageBuilder(SkillVisualPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SkillVisualPacket::encode)
                .decoder(SkillVisualPacket::decode)
                .consumerMainThread(SkillVisualPacket::handle)
                .add();

        CHANNEL.messageBuilder(SystemNoticePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SystemNoticePacket::encode)
                .decoder(SystemNoticePacket::decode)
                .consumerMainThread(SystemNoticePacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncWaypointsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncWaypointsPacket::encode)
                .decoder(SyncWaypointsPacket::decode)
                .consumerMainThread(SyncWaypointsPacket::handle)
                .add();
        CHANNEL.messageBuilder(WaypointTravelPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WaypointTravelPacket::encode)
                .decoder(WaypointTravelPacket::decode)
                .consumerMainThread(WaypointTravelPacket::handle)
                .add();
        CHANNEL.messageBuilder(RenameWaypointPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RenameWaypointPacket::encode)
                .decoder(RenameWaypointPacket::decode)
                .consumerMainThread(RenameWaypointPacket::handle)
                .add();
        CHANNEL.messageBuilder(DeleteWaypointPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DeleteWaypointPacket::encode)
                .decoder(DeleteWaypointPacket::decode)
                .consumerMainThread(DeleteWaypointPacket::handle)
                .add();
        CHANNEL.messageBuilder(RequestWaypointRenamePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(RequestWaypointRenamePacket::encode)
                .decoder(RequestWaypointRenamePacket::decode)
                .consumerMainThread(RequestWaypointRenamePacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncCompanionsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncCompanionsPacket::encode)
                .decoder(SyncCompanionsPacket::decode)
                .consumerMainThread(SyncCompanionsPacket::handle)
                .add();
        CHANNEL.messageBuilder(SpendCompanionPointPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(SpendCompanionPointPacket::encode)
                .decoder(SpendCompanionPointPacket::decode)
                .consumerMainThread(SpendCompanionPointPacket::handle)
                .add();
        CHANNEL.messageBuilder(UseBondCrystalPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(UseBondCrystalPacket::encode)
                .decoder(UseBondCrystalPacket::decode)
                .consumerMainThread(UseBondCrystalPacket::handle)
                .add();

        CHANNEL.messageBuilder(OpenBackpackPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(OpenBackpackPacket::encode)
                .decoder(OpenBackpackPacket::decode)
                .consumerMainThread(OpenBackpackPacket::handle)
                .add();

        CHANNEL.messageBuilder(MeleeAttackPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(MeleeAttackPacket::encode)
                .decoder(MeleeAttackPacket::decode)
                .consumerMainThread(MeleeAttackPacket::handle)
                .add();

        CHANNEL.messageBuilder(GuardPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(GuardPacket::encode)
                .decoder(GuardPacket::decode)
                .consumerMainThread(GuardPacket::handle)
                .add();
        CHANNEL.messageBuilder(ParryFeedbackPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(ParryFeedbackPacket::encode)
                .decoder(ParryFeedbackPacket::decode)
                .consumerMainThread(ParryFeedbackPacket::handle)
                .add();

        CHANNEL.messageBuilder(AfterimagePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(AfterimagePacket::encode)
                .decoder(AfterimagePacket::decode)
                .consumerMainThread(AfterimagePacket::handle)
                .add();

        CHANNEL.messageBuilder(SealedZoneSyncPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SealedZoneSyncPacket::encode)
                .decoder(SealedZoneSyncPacket::decode)
                .consumerMainThread(SealedZoneSyncPacket::handle)
                .add();

        CHANNEL.messageBuilder(SyncExplorationPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncExplorationPacket::encode)
                .decoder(SyncExplorationPacket::decode)
                .consumerMainThread(SyncExplorationPacket::handle)
                .add();

        CHANNEL.messageBuilder(CastInputPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(CastInputPacket::encode).decoder(CastInputPacket::decode).consumerMainThread(CastInputPacket::handle).add();
        CHANNEL.messageBuilder(CastStatePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(CastStatePacket::encode).decoder(CastStatePacket::decode).consumerMainThread(CastStatePacket::handle).add();
        CHANNEL.messageBuilder(SpellFxPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SpellFxPacket::encode).decoder(SpellFxPacket::decode).consumerMainThread(SpellFxPacket::handle).add();
        CHANNEL.messageBuilder(WeatherZonePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(WeatherZonePacket::encode).decoder(WeatherZonePacket::decode).consumerMainThread(WeatherZonePacket::handle).add();
        CHANNEL.messageBuilder(WardPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(WardPacket::encode).decoder(WardPacket::decode).consumerMainThread(WardPacket::handle).add();
        CHANNEL.messageBuilder(WardStatePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(WardStatePacket::encode).decoder(WardStatePacket::decode).consumerMainThread(WardStatePacket::handle).add();
        CHANNEL.messageBuilder(GroundRipplePacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(GroundRipplePacket::encode).decoder(GroundRipplePacket::decode).consumerMainThread(GroundRipplePacket::handle).add();
        CHANNEL.messageBuilder(CloudStirPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(CloudStirPacket::encode).decoder(CloudStirPacket::decode).consumerMainThread(CloudStirPacket::handle).add();
        CHANNEL.messageBuilder(SensedMobsPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SensedMobsPacket::encode).decoder(SensedMobsPacket::decode).consumerMainThread(SensedMobsPacket::handle).add();
        CHANNEL.messageBuilder(TestWandPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(TestWandPacket::encode).decoder(TestWandPacket::decode).consumerMainThread(TestWandPacket::handle).add();
        CHANNEL.messageBuilder(SpellWheelPacket.class, NetworkDirection.PLAY_TO_SERVER).encoder(SpellWheelPacket::encode).decoder(SpellWheelPacket::decode).consumerMainThread(SpellWheelPacket::handle).add();
        CHANNEL.messageBuilder(SpellWheelDataPacket.class, NetworkDirection.PLAY_TO_CLIENT).encoder(SpellWheelDataPacket::encode).decoder(SpellWheelDataPacket::decode).consumerMainThread(SpellWheelDataPacket::handle).add();

        CHANNEL.messageBuilder(SyncWalletPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncWalletPacket::encode)
                .decoder(SyncWalletPacket::decode)
                .consumerMainThread(SyncWalletPacket::handle)
                .add();

        CHANNEL.messageBuilder(WyvernControlPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WyvernControlPacket::encode)
                .decoder(WyvernControlPacket::decode)
                .consumerMainThread(WyvernControlPacket::handle)
                .add();
        CHANNEL.messageBuilder(WyvernAttackPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(WyvernAttackPacket::encode)
                .decoder(WyvernAttackPacket::decode)
                .consumerMainThread(WyvernAttackPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenHiddenTrialPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenHiddenTrialPacket::encode)
                .decoder(OpenHiddenTrialPacket::decode)
                .consumerMainThread(OpenHiddenTrialPacket::handle)
                .add();
        CHANNEL.messageBuilder(HiddenTrialChoicePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(HiddenTrialChoicePacket::encode)
                .decoder(HiddenTrialChoicePacket::decode)
                .consumerMainThread(HiddenTrialChoicePacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncNpcMomentsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncNpcMomentsPacket::encode)
                .decoder(SyncNpcMomentsPacket::decode)
                .consumerMainThread(SyncNpcMomentsPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncRedGateClockPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncRedGateClockPacket::encode)
                .decoder(SyncRedGateClockPacket::decode)
                .consumerMainThread(SyncRedGateClockPacket::handle)
                .add();
        CHANNEL.messageBuilder(BicycleInputPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BicycleInputPacket::encode)
                .decoder(BicycleInputPacket::decode)
                .consumerMainThread(BicycleInputPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenTrainTicketPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenTrainTicketPacket::encode)
                .decoder(OpenTrainTicketPacket::decode)
                .consumerMainThread(OpenTrainTicketPacket::handle)
                .add();
        CHANNEL.messageBuilder(BuyTrainTicketPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(BuyTrainTicketPacket::encode)
                .decoder(BuyTrainTicketPacket::decode)
                .consumerMainThread(BuyTrainTicketPacket::handle)
                .add();
        CHANNEL.messageBuilder(LineTrainPathPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(LineTrainPathPacket::encode)
                .decoder(LineTrainPathPacket::decode)
                .consumerMainThread(LineTrainPathPacket::handle)
                .add();
        CHANNEL.messageBuilder(TrainWalkPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TrainWalkPacket::encode)
                .decoder(TrainWalkPacket::decode)
                .consumerMainThread(TrainWalkPacket::handle)
                .add();
        CHANNEL.messageBuilder(TrainUsePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(TrainUsePacket::encode)
                .decoder(TrainUsePacket::decode)
                .consumerMainThread(TrainUsePacket::handle)
                .add();
        CHANNEL.messageBuilder(TrainFadePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(TrainFadePacket::encode)
                .decoder(TrainFadePacket::decode)
                .consumerMainThread(TrainFadePacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncMoveSetsPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncMoveSetsPacket::encode)
                .decoder(SyncMoveSetsPacket::decode)
                .consumerMainThread(SyncMoveSetsPacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncStaminaPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncStaminaPacket::encode)
                .decoder(SyncStaminaPacket::decode)
                .consumerMainThread(SyncStaminaPacket::handle)
                .add();
        CHANNEL.messageBuilder(com.projectzero.training.TrainingLockOnPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.projectzero.training.TrainingLockOnPacket::encode)
                .decoder(com.projectzero.training.TrainingLockOnPacket::decode)
                .consumerMainThread(com.projectzero.training.TrainingLockOnPacket::handle)
                .add();
        CHANNEL.messageBuilder(com.projectzero.combat.dodge.DodgePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(com.projectzero.combat.dodge.DodgePacket::encode)
                .decoder(com.projectzero.combat.dodge.DodgePacket::decode)
                .consumerMainThread(com.projectzero.combat.dodge.DodgePacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenDuelRequestPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenDuelRequestPacket::encode)
                .decoder(OpenDuelRequestPacket::decode)
                .consumerMainThread(OpenDuelRequestPacket::handle)
                .add();
        CHANNEL.messageBuilder(DuelResponsePacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(DuelResponsePacket::encode)
                .decoder(DuelResponsePacket::decode)
                .consumerMainThread(DuelResponsePacket::handle)
                .add();
        CHANNEL.messageBuilder(SyncGuidePacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(SyncGuidePacket::encode)
                .decoder(SyncGuidePacket::decode)
                .consumerMainThread(SyncGuidePacket::handle)
                .add();
        CHANNEL.messageBuilder(ClaimGuideRewardPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ClaimGuideRewardPacket::encode)
                .decoder(ClaimGuideRewardPacket::decode)
                .consumerMainThread(ClaimGuideRewardPacket::handle)
                .add();
        CHANNEL.messageBuilder(ElevatorCallPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(ElevatorCallPacket::encode)
                .decoder(ElevatorCallPacket::decode)
                .consumerMainThread(ElevatorCallPacket::handle)
                .add();
        CHANNEL.messageBuilder(OpenVendingPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenVendingPacket::encode).decoder(OpenVendingPacket::decode)
                .consumerMainThread(OpenVendingPacket::handle).add();
        CHANNEL.messageBuilder(VendingBuyPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(VendingBuyPacket::encode).decoder(VendingBuyPacket::decode)
                .consumerMainThread(VendingBuyPacket::handle).add();
        CHANNEL.messageBuilder(EnemyGlyphPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(EnemyGlyphPacket::encode).decoder(EnemyGlyphPacket::decode)
                .consumerMainThread(EnemyGlyphPacket::handle).add();
        CHANNEL.messageBuilder(WorldGlyphPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(WorldGlyphPacket::encode).decoder(WorldGlyphPacket::decode)
                .consumerMainThread(WorldGlyphPacket::handle).add();
        CHANNEL.messageBuilder(CableLinesPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(CableLinesPacket::encode).decoder(CableLinesPacket::decode)
                .consumerMainThread(CableLinesPacket::handle).add();
        CHANNEL.messageBuilder(OpenCrownPacket.class, NetworkDirection.PLAY_TO_CLIENT)
                .encoder(OpenCrownPacket::encode).decoder(OpenCrownPacket::decode)
                .consumerMainThread(OpenCrownPacket::handle).add();
        CHANNEL.messageBuilder(CrownActionPacket.class, NetworkDirection.PLAY_TO_SERVER)
                .encoder(CrownActionPacket::encode).decoder(CrownActionPacket::decode)
                .consumerMainThread(CrownActionPacket::handle).add();
        CHANNEL.messageBuilder(GesturePacket.class)
                .encoder(GesturePacket::encode).decoder(GesturePacket::decode)
                .consumerMainThread(GesturePacket::handle).add();
        CHANNEL.messageBuilder(WalkStylePacket.class)
                .encoder(WalkStylePacket::encode).decoder(WalkStylePacket::decode)
                .consumerMainThread(WalkStylePacket::handle).add();
    }

    public static void sendToPlayer(ServerPlayer player, Object message) {
        CHANNEL.send(message, PacketDistributor.PLAYER.with(player));
    }

    /** Sends to {@code player} and every client tracking them. */
    public static void sendToTrackingAndSelf(ServerPlayer player, Object message) {
        CHANNEL.send(message, PacketDistributor.TRACKING_ENTITY_AND_SELF.with(player));
        if (message instanceof SpellFxPacket fx) com.projectzero.nature.cloud.CloudStir.onSpellFx(player, fx);
    }

    /** Sends only to other clients tracking {@code player}; the owner already started the local pose. */
    public static void sendToTracking(ServerPlayer player, Object message) {
        CHANNEL.send(message, PacketDistributor.TRACKING_ENTITY.with(player));
    }

    /** Sends to every client tracking {@code entity} (and the entity itself if it is a player). */
    public static void sendToTrackingEntity(net.minecraft.world.entity.Entity entity, Object message) {
        CHANNEL.send(message, PacketDistributor.TRACKING_ENTITY_AND_SELF.with(entity));
    }

    /** Sends to every client that has the chunk at {@code pos} loaded. */
    public static void sendNear(net.minecraft.server.level.ServerLevel level, net.minecraft.core.BlockPos pos, Object message) {
        CHANNEL.send(message, PacketDistributor.TRACKING_CHUNK.with(level.getChunkAt(pos)));
    }

    public static void sendToServer(Object message) {
        CHANNEL.send(message, PacketDistributor.SERVER.noArg());
    }
}
