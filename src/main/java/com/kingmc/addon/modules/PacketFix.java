package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;

public class PacketFix extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Boolean> absorbCorrections = sg.add(new BoolSetting.Builder()
        .name("absorb-corrections")
        .description("Hấp thụ correction liên tiếp trong 500ms để tránh khựng.")
        .defaultValue(true).build());

    private final Setting<Boolean> smoothPackets = sg.add(new BoolSetting.Builder()
        .name("smooth-packets").defaultValue(true).build());

    private long lastCorrectionMs = 0;
    private long lastPacketMs     = 0;
    private int  suppressCount    = 0;

    public PacketFix() {
        super(KingMCCategory.CATEGORY, "packet-fix",
              "Fix khựng rubberbanding. Smooth movement packets.");
    }

    @Override
    public void onActivate() {
        lastCorrectionMs = 0;
        lastPacketMs     = System.currentTimeMillis();
        suppressCount    = 0;
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!absorbCorrections.get()) return;
        if (!(event.packet instanceof PlayerPositionLookS2CPacket)) return;

        long now = System.currentTimeMillis();
        if (now - lastCorrectionMs < 500) {
            event.cancel();
            suppressCount++;
        }
        lastCorrectionMs = now;
    }

    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        if (!smoothPackets.get()) return;
        if (!(event.packet instanceof PlayerMoveC2SPacket)) return;

        long now = System.currentTimeMillis();
        if (now - lastPacketMs < 45) { event.cancel(); return; }
        lastPacketMs = now;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null || suppressCount == 0) return;
        if (suppressCount % 10 == 0) {
            mc.player.sendMessage(
                net.minecraft.text.Text.literal("[PacketFix] Hấp thụ " + suppressCount + " corrections."), true);
        }
    }
}
