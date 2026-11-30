package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.s2c.play.EntityVelocityUpdateS2CPacket;

public class Velocity extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Double> horizontal = sg.add(new DoubleSetting.Builder()
        .name("horizontal").description("% knockback ngang (0 = không bị đẩy).")
        .defaultValue(0).min(0).sliderMax(100).build());

    private final Setting<Double> vertical = sg.add(new DoubleSetting.Builder()
        .name("vertical").description("% knockback dọc.")
        .defaultValue(0).min(0).sliderMax(100).build());

    public Velocity() {
        super(KingMCCategory.CATEGORY, "anti-velocity",
              "Giảm/loại bỏ knockback nhận được.");
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (!(event.packet instanceof EntityVelocityUpdateS2CPacket pkt)) return;
        if (mc.player == null) return;
        if (pkt.getEntityId() != mc.player.getId()) return;

        double h = horizontal.get() / 100.0;
        double v = vertical.get()   / 100.0;

        try {
            var velX = EntityVelocityUpdateS2CPacket.class.getDeclaredField("velocityX");
            var velY = EntityVelocityUpdateS2CPacket.class.getDeclaredField("velocityY");
            var velZ = EntityVelocityUpdateS2CPacket.class.getDeclaredField("velocityZ");
            velX.setAccessible(true);
            velY.setAccessible(true);
            velZ.setAccessible(true);
            velX.set(pkt, (int)(pkt.getVelocityX() * h));
            velY.set(pkt, (int)(pkt.getVelocityY() * v));
            velZ.set(pkt, (int)(pkt.getVelocityZ() * h));
        } catch (Exception ignored) {}
    }
}
