package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class AutoPearl extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Double> range = sg.add(new DoubleSetting.Builder()
        .name("trigger-range").description("Dùng pearl khi địch cách bao nhiêu block.")
        .defaultValue(12).min(5).sliderMax(30).build());

    private final Setting<Boolean> flee = sg.add(new BoolSetting.Builder()
        .name("flee-mode").description("Dùng pearl để chạy khi HP thấp.")
        .defaultValue(false).build());

    private final Setting<Double> fleeHp = sg.add(new DoubleSetting.Builder()
        .name("flee-hp").defaultValue(8).min(1).sliderMax(20).build());

    private long lastPearlMs = 0;

    public AutoPearl() {
        super(KingMCCategory.CATEGORY, "auto-pearl",
              "Tự động ném pearl khi địch gần hoặc khi HP thấp.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        if (System.currentTimeMillis() - lastPearlMs < 2000) return;

        boolean shouldPearl = false;
        PlayerEntity nearestEnemy = null;
        double minDist = Double.MAX_VALUE;

        for (PlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player) continue;
            double d = mc.player.distanceTo(p);
            if (d < minDist) { minDist = d; nearestEnemy = p; }
        }

        if (flee.get() && mc.player.getHealth() < fleeHp.get()) {
            shouldPearl = true;
        } else if (nearestEnemy != null && minDist < range.get()) {
            shouldPearl = true;
        }

        if (!shouldPearl) return;

        int pearlSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.ENDER_PEARL) {
                pearlSlot = i; break;
            }
        }
        if (pearlSlot == -1) return;

        int prev = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().selectedSlot = pearlSlot;
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.player.getInventory().selectedSlot = prev;
        lastPearlMs = System.currentTimeMillis();
    }
        }
