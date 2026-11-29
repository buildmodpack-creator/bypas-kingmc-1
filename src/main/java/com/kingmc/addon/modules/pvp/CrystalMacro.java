package com.kingmc.addon.modules.pvp;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class CrystalMacro extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Double> placeRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("place-range").defaultValue(5).min(1).sliderMax(6).build());

    private final Setting<Integer> delay = sgGeneral.add(new IntSetting.Builder()
        .name("delay-ms").defaultValue(50).min(0).sliderMax(200).build());

    private final Setting<Boolean> antiBan = sgGeneral.add(new BoolSetting.Builder()
        .name("anti-ban").description("Delay ngẫu nhiên giữa place/explode.")
        .defaultValue(true).build());

    private long lastActionMs = 0;
    private boolean phase = false; // false = place, true = explode

    public CrystalMacro() {
        super(KingMCCategory.CATEGORY, "crystal-macro",
              "Giữ chuột trái vào obs → tự place/explode crystal liên tục.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        if (!mc.options.attackKey.isPressed()) return;

        long now = System.currentTimeMillis();
        long d = delay.get() + (antiBan.get() ? (long)(Math.random() * 30) : 0);
        if (now - lastActionMs < d) return;

        // Lấy block đang nhìn vào
        var hit = mc.crosshairTarget;
        if (!(hit instanceof BlockHitResult bhr)) return;
        var state = mc.world.getBlockState(bhr.getBlockPos());
        if (state.getBlock() != Blocks.OBSIDIAN && state.getBlock() != Blocks.BEDROCK) return;

        if (!phase) {
            // Phase 1: Place crystal lên obs
            int crystalSlot = findItem(Items.END_CRYSTAL);
            if (crystalSlot == -1) return;
            int prev = mc.player.getInventory().selectedSlot;
            mc.player.getInventory().selectedSlot = crystalSlot;
            mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND, bhr);
            mc.player.getInventory().selectedSlot = prev;
            phase = true;
        } else {
            // Phase 2: Attack crystal để nổ
            BlockPos crystalPos = bhr.getBlockPos().up();
            for (var entity : mc.world.getEntities()) {
                if (entity instanceof EndCrystalEntity crystal) {
                    if (crystal.getBlockPos().equals(crystalPos) ||
                        crystal.getBlockPos().equals(crystalPos.up())) {
                        mc.interactionManager.attackEntity(mc.player, crystal);
                        mc.player.swingHand(Hand.MAIN_HAND);
                        break;
                    }
                }
            }
            phase = false;
        }
        lastActionMs = now;
    }

    private int findItem(net.minecraft.item.Item item) {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == item) return i;
        }
        return -1;
    }
              }
