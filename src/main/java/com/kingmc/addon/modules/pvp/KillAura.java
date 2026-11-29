package com.kingmc.addon.modules.pvp;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

import java.util.ArrayList;
import java.util.List;

public class KillAura extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").defaultValue(4.5).min(1).sliderMax(6).build());

    private final Setting<Integer> cps = sgGeneral.add(new IntSetting.Builder()
        .name("cps").defaultValue(12).min(1).sliderMax(20).build());

    private final Setting<Boolean> rotate = sgGeneral.add(new BoolSetting.Builder()
        .name("rotate").defaultValue(true).build());

    private final Setting<Boolean> antiBanDelay = sgGeneral.add(new BoolSetting.Builder()
        .name("anti-ban-delay").description("Thêm delay ngẫu nhiên giữa các hit.")
        .defaultValue(true).build());

    private long lastHitMs = 0;

    public KillAura() {
        super(KingMCCategory.CATEGORY, "kill-aura", "360° KillAura không giới hạn góc.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        long now = System.currentTimeMillis();
        long delay = 1000L / cps.get();
        if (antiBanDelay.get()) delay += (long)(Math.random() * 50);
        if (now - lastHitMs < delay) return;

        List<LivingEntity> targets = findTargets();
        if (targets.isEmpty()) return;

        LivingEntity target = targets.get(0);

        if (rotate.get()) rotateToward(target);

        mc.interactionManager.attackEntity(mc.player, target);
        mc.player.swingHand(Hand.MAIN_HAND);
        lastHitMs = now;
    }

    private List<LivingEntity> findTargets() {
        List<LivingEntity> list = new ArrayList<>();
        for (var entity : mc.world.getEntities()) {
            if (!(entity instanceof LivingEntity le)) continue;
            if (le == mc.player) continue;
            if (!le.isAlive()) continue;
            if (mc.player.distanceTo(le) > range.get()) continue;
            list.add(le);
        }
        list.sort((a, b) -> Double.compare(mc.player.distanceTo(a), mc.player.distanceTo(b)));
        return list;
    }

    private void rotateToward(LivingEntity e) {
        var diff  = e.getPos().add(0, e.getHeight()/2, 0).subtract(mc.player.getEyePos());
        double yaw   = Math.toDegrees(Math.atan2(-diff.x, diff.z));
        double pitch = Math.toDegrees(-Math.asin(diff.y / diff.length()));
        mc.player.setYaw((float)yaw);
        mc.player.setPitch((float)pitch);
    }
                }
