package com.kingmc.addon.modules.pvp;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.math.Vec3d;

public class AimBot extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").defaultValue(6).min(1).sliderMax(10).build());

    private final Setting<Double> speed = sgGeneral.add(new DoubleSetting.Builder()
        .name("speed").defaultValue(8).min(1).sliderMax(20).build());

    private final Setting<Boolean> playersOnly = sgGeneral.add(new BoolSetting.Builder()
        .name("players-only").defaultValue(true).build());

    private final Setting<Boolean> aimHead = sgGeneral.add(new BoolSetting.Builder()
        .name("aim-head").defaultValue(true).build());

    private final Setting<Boolean> jitter = sgGeneral.add(new BoolSetting.Builder()
        .name("anti-ban-jitter").description("Thêm noise nhỏ vào rotation để tránh flag aimbot.")
        .defaultValue(true).build());

    private final Setting<Double> jitterAmount = sgGeneral.add(new DoubleSetting.Builder()
        .name("jitter-amount").defaultValue(1.5).min(0).sliderMax(5).build());

    public AimBot() {
        super(KingMCCategory.CATEGORY, "aim-bot", "Tự động ngắm mục tiêu gần nhất.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        LivingEntity target = findTarget();
        if (target == null) return;

        Vec3d aimPos = aimHead.get()
            ? target.getPos().add(0, target.getEyeHeight(target.getPose()), 0)
            : target.getPos().add(0, target.getHeight() / 2, 0);

        Vec3d eyePos = mc.player.getEyePos();
        Vec3d diff   = aimPos.subtract(eyePos);

        double dist  = diff.length();
        double yaw   = Math.toDegrees(Math.atan2(-diff.x, diff.z));
        double pitch = Math.toDegrees(-Math.asin(diff.y / dist));

        float curYaw   = mc.player.getYaw();
        float curPitch = mc.player.getPitch();

        float dYaw   = (float)((yaw   - curYaw)   % 360);
        float dPitch = (float)((pitch - curPitch));

        if (dYaw > 180)  dYaw -= 360;
        if (dYaw < -180) dYaw += 360;

        float s = (float)(speed.get() / 20.0);
        float noise = jitter.get() ? (float)((Math.random() - 0.5) * jitterAmount.get()) : 0;

        mc.player.setYaw(curYaw   + dYaw   * s + noise);
        mc.player.setPitch(curPitch + dPitch * s + noise * 0.5f);
    }

    private LivingEntity findTarget() {
        LivingEntity closest = null;
        double minDist = Double.MAX_VALUE;
        for (var entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity le)) continue;
            if (le == mc.player) continue;
            if (playersOnly.get() && !(le instanceof PlayerEntity)) continue;
            if (!le.isAlive()) continue;
            double d = mc.player.distanceTo(le);
            if (d > range.get()) continue;
            if (d < minDist) { minDist = d; closest = le; }
        }
        return closest;
    }
                                                               }
