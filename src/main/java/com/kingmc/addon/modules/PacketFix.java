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

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> absorbCorrections = sgGeneral.add(new BoolSetting.Builder()
        .name("absorb-corrections")
        .description("Hấp thụ position correction nhỏ từ server để tránh khựng.")
        .defaultValue(true).build());

    private final Setting<Double> correctionThreshold = sgGeneral.add(new DoubleSetting.Builder()
        .name("correction-threshold")
        .defaultValue(0.5).min(0.1).sliderMax(2.0).build());

    private final Setting<Boolean> smoothPackets = sgGeneral.add(new BoolSetting.Builder()
        .name("smooth-packets")
        .defaultValue(true).build());

    private long lastPacketMs = 0;
    private int  suppressedCorrections = 0;

    public PacketFix() {
        super(KingMCCategory.CATEGORY, "packet-fix",
              "Fix khựng rubberbanding. Smooth movement packets.");
    }

    @Override
    public void onActivate() {
        suppressedCorrections = 0;
        lastPacketMs = System.currentTimeMillis();
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (mc.player == null) return;

        if (absorbCorrections.get() && event.packet instanceof PlayerPositionLookS2CPacket pkt) {
            // 1.21.4 — dùng teleport destination fields trực tiếp
            double serverX = pkt.position().x;
            double serverY = pkt.position().y;
            double serverZ = pkt.position().z;

            double dx = Math.abs(serverX - mc.player.getX());
            double dy = Math.abs(serverY - mc.player.getY());
            double dz = Math.abs(serverZ - mc.player.getZ());
            double dist = Math.sqrt(dx*dx + dy*dy + dz*dz);

            if (dist < correctionThreshold.get()) {
                event.cancel();
                suppressedCorrections++;
            }
        }
    }

    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        if (!smoothPackets.get()) return;
        if (!(event.packet instanceof PlayerMoveC2SPacket)) return;

        long now = System.currentTimeMillis();
        if (now - lastPacketMs < 45) {
            event.cancel();
            return;
        }
        lastPacketMs = now;
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;
        if (suppressedCorrections > 0 && suppressedCorrections % 10 == 0) {
            mc.player.sendMessage(net.minecraft.text.Text.literal(
                "[PacketFix] Hấp thụ " + suppressedCorrections + " corrections."), true);
        }
    }
}
