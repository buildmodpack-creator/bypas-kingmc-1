package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class AutoTotem extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> hpThreshold = sg.add(new IntSetting.Builder()
        .name("hp-threshold").description("Đặt totem vào offhand khi HP thấp hơn.")
        .defaultValue(10).min(1).sliderMax(20).build());

    private final Setting<Boolean> always = sg.add(new BoolSetting.Builder()
        .name("always").description("Luôn giữ totem ở offhand.")
        .defaultValue(true).build());

    public AutoTotem() {
        super(KingMCCategory.CATEGORY, "auto-totem",
              "Tự động giữ totem ở offhand.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        boolean needTotem = always.get()
            || mc.player.getHealth() < hpThreshold.get();

        if (!needTotem) return;

        // Kiểm tra offhand đã có totem chưa
        if (mc.player.getOffHandStack().getItem() == Items.TOTEM_OF_UNDYING) return;

        // Tìm totem trong inventory
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.TOTEM_OF_UNDYING) {
                // Swap vào offhand (slot 45 trong screen handler)
                int screenSlot = i < 9 ? i + 36 : i;
                mc.interactionManager.clickSlot(
                    mc.player.currentScreenHandler.syncId,
                    screenSlot, 40,
                    SlotActionType.SWAP, mc.player);
                return;
            }
        }
    }
    }
