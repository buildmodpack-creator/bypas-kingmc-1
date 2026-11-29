package com.kingmc.addon.modules.pvp;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class AnchorMacro extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay-ms").defaultValue(60).min(0).sliderMax(300).build());

    private final Setting<Boolean> antiBan = sgGeneral.add(new BoolSetting.Builder()
        .name("anti-ban").defaultValue(true).build());

    private final Setting<Boolean> obsUnderFeet = sgGeneral.add(new BoolSetting.Builder()
        .name("obs-under-feet").defaultValue(true).build());

    private long lastMs = 0;
    private int  phase  = 0; // 0=place anchor, 1=place obs, 2=explode

    public AnchorMacro() {
        super(KingMCCategory.CATEGORY, "anchor-macro",
              "Tự place anchor → đặt obs dưới chân → nổ. Giữ chuột trái.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        if (!mc.options.attackKey.isPressed()) { phase = 0; return; }

        long now = System.currentTimeMillis();
        long d   = delay.get() + (antiBan.get() ? (long)(Math.random() * 40) : 0);
        if (now - lastMs < d) return;

        switch (phase) {
            case 0 -> { // Place anchor
                var hit = mc.crosshairTarget;
                if (!(hit instanceof BlockHitResult bhr)) return;
                int slot = findItem(Items.RESPAWN_ANCHOR);
                if (slot == -1) return;
                int prev = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = slot;
                mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
                mc.player.getInventory().selectedSlot = prev;
                phase = 1;
            }
            case 1 -> { // Place obs under feet
                if (obsUnderFeet.get()) {
                    var under = mc.player.getBlockPos().down();
                    if (mc.world.getBlockState(under).isAir()) {
                        int slot = findItem(Items.OBSIDIAN);
                        if (slot != -1) {
                            int prev = mc.player.getInventory().selectedSlot;
                            mc.player.getInventory().selectedSlot = slot;
                            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                                new BlockHitResult(Vec3d.ofCenter(under), Direction.UP, under, false));
                            mc.player.getInventory().selectedSlot = prev;
                        }
                    }
                }
                phase = 2;
            }
            case 2 -> { // Explode anchor (right click)
                var hit = mc.crosshairTarget;
                if (!(hit instanceof BlockHitResult bhr)) { phase = 0; return; }
                // Tìm anchor vừa đặt
                var checkPos = bhr.getBlockPos().offset(bhr.getSide());
                if (mc.world.getBlockState(checkPos).getBlock() == Blocks.RESPAWN_ANCHOR) {
                    mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
                        new BlockHitResult(Vec3d.ofCenter(checkPos), Direction.UP, checkPos, false));
                }
                phase = 0;
            }
        }
        lastMs = now;
    }

    private int findItem(net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == item) return i;
        }
        return -1;
    }
                  }
