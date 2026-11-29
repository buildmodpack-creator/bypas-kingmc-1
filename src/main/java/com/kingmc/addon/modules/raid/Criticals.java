package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;

public class Criticals extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    public enum Mode { PACKET, JUMP }

    private final Setting<Mode> mode = sg.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("PACKET: gửi packet giả. JUMP: nhảy nhỏ trước khi đánh.")
        .defaultValue(Mode.PACKET).build());

    private boolean sending = false;

    public Criticals() {
        super(KingMCCategory.CATEGORY, "criticals",
              "Tự động đánh critical hit mọi lúc.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        if (mode.get() != Mode.JUMP) return;
        if (!mc.player.isOnGround()) return;
        // Jump nhẹ để trigger critical
        mc.player.jump();
    }

    // PACKET mode: inject fake fall packets trước khi attack
    public void triggerPacketCritical() {
        if (mc.player == null || mode.get() != Mode.PACKET) return;
        double x = mc.player.getX();
        double y = mc.player.getY();
        double z = mc.player.getZ();
        boolean onGround = mc.player.isOnGround();

        // Gửi sequence packets để fake fall distance
        mc.player.networkHandler.sendPacket(
            new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, mc.player.horizontalCollision));
        mc.player.networkHandler.sendPacket(
            new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, false, mc.player.horizontalCollision));
        mc.player.networkHandler.sendPacket(
            new PlayerMoveC2SPacket.PositionAndOnGround(x, y + 0.0625, z, false, mc.player.horizontalCollision));
        mc.player.networkHandler.sendPacket(
            new PlayerMoveC2SPacket.PositionAndOnGround(x, y, z, onGround, mc.player.horizontalCollision));
    }
}
