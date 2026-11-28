package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.network.packet.s2c.play.BlockUpdateS2CPacket;
import net.minecraft.util.math.BlockPos;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class AntiXRayBypass extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> blockUpdateTrack = sgGeneral.add(new BoolSetting.Builder()
        .name("block-update-tracking").defaultValue(true).build());

    private final Set<BlockPos> revealedPositions = new HashSet<>();

    public AntiXRayBypass() {
        super(KingMCCategory.CATEGORY, "anti-xray-bypass",
              "Tracks server block reveals to avoid X-ray anti-cheat flags.");
    }

    @Override
    public void onDeactivate() { revealedPositions.clear(); }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!blockUpdateTrack.get()) return;
        if (event.packet instanceof BlockUpdateS2CPacket pkt) {
            if (isValuableBlock(pkt.getState())) revealedPositions.add(pkt.getPos());
        }
    }

    private boolean isValuableBlock(BlockState state) {
        Block b = state.getBlock();
        return b == Blocks.DIAMOND_ORE || b == Blocks.DEEPSLATE_DIAMOND_ORE
            || b == Blocks.ANCIENT_DEBRIS
            || b == Blocks.GOLD_ORE    || b == Blocks.DEEPSLATE_GOLD_ORE
            || b == Blocks.IRON_ORE    || b == Blocks.DEEPSLATE_IRON_ORE
            || b == Blocks.CHEST       || b == Blocks.TRAPPED_CHEST
            || b == Blocks.BARREL;
    }

    public boolean isRevealed(BlockPos pos) { return revealedPositions.contains(pos); }
    public Set<BlockPos> getRevealed() { return Collections.unmodifiableSet(revealedPositions); }
}
