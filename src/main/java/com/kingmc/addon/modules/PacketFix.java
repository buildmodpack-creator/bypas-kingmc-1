package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import net.minecraft.network.packet.s2c.play.PlayerPositionLookS2CPacket;

import java.util.ArrayDeque;
import java.util.Deque;

/**
 * PacketFix — fix khựng rubberbanding, smooth movement packets.
 *
 * Nguyên nhân khựng:
 * - Server gửi PlayerPositionLook (teleport) khi detect movement bất thường
 * - Client gửi packet quá nhanh / quá chậm
 *
 * Fix:
 * - Smooth packet rate về đúng 20 packet/s (1 per tick)
 * - Absorb position corrections nhẹ (< threshold)
 * - Queue overflow protection
 */
public class PacketFix extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> absorbCorrections = sgGeneral.add(new BoolSetting.Builder()
        .name("absorb-corrections")
        .description("Hấp thụ position correction nhỏ từ server (< threshold) để tránh khựng.")
        .defaultValue(true).build());

    private final Setting<Double> correctionThreshold = sgGeneral.add(new DoubleSetting.Builder()
        .name("correction-threshold")
        .description("Block. Correction nhỏ hơn giá trị này sẽ bị ignore.")
        .defaultValue(0.5).min(0.1).sliderMax(2.0).build());

    private final Setting<Boolean> smoothPackets = sgGeneral.add(new BoolSetting.Builder()
        .name("smooth-packets")
        .description("Giữ packet rate đều 1 packet/tick.")
        .defaultValue(true).build());

    private final Setting<Boolean> noRubberband = sgGeneral.add(new BoolSetting.Builder()
        .name("no-rubberband")
        .description("Predict và cancel rubberband animation.")
        .defaultValue(true).build());

    private long lastPacketMs = 0;
    private int  suppressedCorrections = 0;

    public PacketFix() {
        super(KingMCCategory.CATEGORY, "packet-fix",
              "Fix khựng rubberbanding. Smooth movement packets. Hấp thụ correction nhỏ.");
    }

    @Override
    public void onActivate() {
        suppressedCorrections = 0;
        lastPacketMs = System.currentTimeMillis();
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (mc.player == null) return;

        // Absorb nhỏ position corrections
        if (absorbCorrections.get() && event.packet instanceof PlayerPositionLookS2CPacket pkt) {
            double dx = Math.abs(pkt.getX() - mc.player.getX());
            double dy = Math.abs(pkt.getY() - mc.player.getY());
            double dz = Math.abs(pkt.getZ() - mc.player.getZ());
            double dist = Math.sqrt(dx*dx + dy*dy + dz*dz);

            if (dist < correctionThreshold.get()) {
                // Correction nhỏ — cancel để tránh khựng
                event.cancel();
                suppressedCorrections++;
                return;
            }
        }
    }

    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        if (!smoothPackets.get()) return;
        if (!(event.packet instanceof PlayerMoveC2SPacket)) return;

        // Giữ packet rate đều — không gửi quá 1 packet per 50ms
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
                "[PacketFix] Đã hấp thụ " + suppressedCorrections + " corrections."), true);
        }
    }
}
