package com.kingmc.addon.modules.pvp;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class AnchorSafe extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    public enum Mode {
        MANUAL,   // Chuột phải anchor → nổ → tự đặt obs dưới chân
        AUTO      // Đặt anchor ra là tự nổ luôn
    }

    private final Setting<Mode> mode = sgGeneral.add(new EnumSetting.Builder<Mode>()
        .name("mode")
        .description("MANUAL: chuột phải mới nổ. AUTO: đặt ra nổ liền.")
        .defaultValue(Mode.MANUAL).build());

    private final Setting<Boolean> placeObs = sgGeneral.add(new BoolSetting.Builder()
        .name("place-obs-under-feet")
        .description("Tự đặt obsidian dưới chân để giảm sát thương.")
        .defaultValue(true).build());

    private BlockPos lastAnchorPos = null;
    private boolean  waitingExplode = false;

    public AnchorSafe() {
        super(KingMCCategory.CATEGORY, "anchor-safe",
              "Anchor tự nổ + tự đặt obs dưới chân để giảm sát thương.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        // AUTO mode: scan hotbar tìm anchor, đặt và nổ ngay
        if (mode.get() == Mode.AUTO) {
            BlockPos feet = mc.player.getBlockPos();
            var crosshair = mc.crosshairTarget;
            if (crosshair instanceof net.minecraft.util.hit.BlockHitResult bhr) {
                BlockPos target = bhr.getBlockPos().offset(bhr.getSide());
                // Nếu tay đang cầm anchor
                var stack = mc.player.getMainHandStack();
                if (stack.getItem() == Items.RESPAWN_ANCHOR) {
                    // Đặt anchor
                    placeBlock(target);
                    lastAnchorPos = target;
                    waitingExplode = true;
                }
            }
        }

        // Nếu đang chờ nổ → right click anchor để nổ
        if (waitingExplode && lastAnchorPos != null) {
            var state = mc.world.getBlockState(lastAnchorPos);
            if (state.getBlock() == Blocks.RESPAWN_ANCHOR) {
                // Đặt obs dưới chân trước
                if (placeObs.get()) placeObsUnderFeet();
                // Right click để nổ
                rightClickBlock(lastAnchorPos);
                waitingExplode = false;
                lastAnchorPos = null;
            } else {
                waitingExplode = false;
            }
        }
    }

    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        // MANUAL mode: detect khi người chơi right click anchor
        if (mode.get() != Mode.MANUAL) return;
        if (!(event.packet instanceof PlayerInteractBlockC2SPacket pkt)) return;
        BlockPos pos = pkt.getBlockHitResult().getBlockPos();
        if (mc.world == null) return;
        var state = mc.world.getBlockState(pos);
        if (state.getBlock() == Blocks.RESPAWN_ANCHOR) {
            if (placeObs.get()) placeObsUnderFeet();
        }
    }

    private void placeObsUnderFeet() {
        if (mc.player == null || mc.world == null) return;
        BlockPos underFeet = mc.player.getBlockPos().down();
        if (!mc.world.getBlockState(underFeet).isAir()) return;

        // Tìm obsidian trong hotbar
        int obsSlot = -1;
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.OBSIDIAN) {
                obsSlot = i; break;
            }
        }
        if (obsSlot == -1) return;

        int prev = mc.player.getInventory().selectedSlot;
        mc.player.getInventory().selectedSlot = obsSlot;
        placeBlock(underFeet);
        mc.player.getInventory().selectedSlot = prev;
    }

    private void placeBlock(BlockPos pos) {
        if (mc.interactionManager == null) return;
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
            new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
    }

    private void rightClickBlock(BlockPos pos) {
        if (mc.interactionManager == null) return;
        mc.interactionManager.interactBlock(mc.player, Hand.MAIN_HAND,
            new BlockHitResult(Vec3d.ofCenter(pos), Direction.UP, pos, false));
    }
        }
