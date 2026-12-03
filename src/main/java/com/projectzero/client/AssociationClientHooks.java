package com.projectzero.client;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
public final class AssociationClientHooks { private AssociationClientHooks(){} public static void open(BlockPos pos){Minecraft.getInstance().setScreen(new AssociationScreen(pos));} public static void openAppraiser(int entityId){Minecraft.getInstance().setScreen(new AppraiserScreen(entityId));} public static void objective(String line,BlockPos pos){MinimapOverlay.setObjective(line.isEmpty()?null:net.minecraft.network.chat.Component.literal(line),pos);} }
