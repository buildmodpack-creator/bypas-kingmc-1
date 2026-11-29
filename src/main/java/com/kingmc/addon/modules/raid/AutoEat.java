package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.*;
import net.minecraft.util.Hand;

public class AutoEat extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> hungerThreshold = sg.add(new IntSetting.Builder()
        .name("hunger-threshold").defaultValue(15).min(1).sliderMax(20).build());

    private final Setting<Double> hpThreshold = sg.add(new DoubleSetting.Builder()
        .name("hp-threshold").defaultValue(14).min(1).sliderMax(20).build());

    public AutoEat() {
        super(KingMCCategory.CATEGORY, "auto-eat", "Tự động ăn khi đói hoặc máu thấp.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        boolean needEat = mc.player.getHungerManager().getFoodLevel() < hungerThreshold.get()
                       || mc.player.getHealth() < hpThreshold.get();

        if (!needEat) return;

        int foodSlot = -1;
        for (int i = 0; i < 9; i++) {
            var item = mc.player.getInventory().getStack(i).getItem();
            if (isFood(item)) { foodSlot = i; break; }
        }
        if (foodSlot == -1) return;

        int prev = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().selectedSlot = foodSlot;
        mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
        mc.options.useKey.setPressed(true);
        mc.player.getInventory().selectedSlot = prev;
    }

    private boolean isFood(Item item) {
        // 1.21.4 — dùng food component thay vì instanceof
        return item.getComponents().contains(
            net.minecraft.component.DataComponentTypes.FOOD);
    }
}
