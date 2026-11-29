package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.block.BlockState;
import net.minecraft.util.math.BlockPos;

import java.util.*;

/**
 * HoleESP — tìm và highlight hole an toàn (bedrock hole, obsidian hole).
 *
 * Hole hợp lệ: 4 mặt xung quanh + đáy là bedrock hoặc obsidian.
 * Phân loại:
 * - SAFE    = tất cả 5 mặt là bedrock
 * - PARTIAL = có obsidian, không hoàn toàn bedrock
 * - UNSAFE  = có block thường (phá được)
 */
public class HoleESP extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> range = sg.add(new IntSetting.Builder()
        .name("range").defaultValue(10).min(2).sliderMax(20).build());

    private final Setting<Integer> scanInterval = sg.add(new IntSetting.Builder()
        .name("scan-interval-ticks").defaultValue(10).min(1).sliderMax(40).build());

    private final Setting<Boolean> showSafe = sg.add(new BoolSetting.Builder()
        .name("show-safe").description("Hole toàn bedrock.").defaultValue(true).build());

    private final Setting<Boolean> showPartial = sg.add(new BoolSetting.Builder()
        .name("show-partial").description("Hole có obsidian.").defaultValue(true).build());

    private final Setting<Boolean> showUnsafe = sg.add(new BoolSetting.Builder()
        .name("show-unsafe").description("Hole có block thường.").defaultValue(false).build());

    private final Setting<SettingColor> safeColor = sg.add(new ColorSetting.Builder()
        .name("safe-color").defaultValue(new SettingColor(0, 255, 0, 150)).build());

    private final Setting<SettingColor> partialColor = sg.add(new ColorSetting.Builder()
        .name("partial-color").defaultValue(new SettingColor(255, 165, 0, 150)).build());

    private final Setting<SettingColor> unsafeColor = sg.add(new ColorSetting.Builder()
        .name("unsafe-color").defaultValue(new SettingColor(255, 50, 50, 150)).build());

    private final Setting<Boolean> fillTop = sg.add(new BoolSetting.Builder()
        .name("fill-top").description("Vẽ mặt trên hole.").defaultValue(true).build());

    public enum HoleType { SAFE, PARTIAL, UNSAFE }

    private final Map<BlockPos, HoleType> holes = new LinkedHashMap<>();
    private int tick = 0;

    public HoleESP() {
        super(KingMCCategory.CATEGORY, "hole-esp",
              "Tìm và highlight hole an toàn (bedrock/obsidian hole).");
    }

    @Override
    public void onDeactivate() { holes.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++tick < scanInterval.get()) return;
        tick = 0;

        holes.clear();
        BlockPos playerPos = mc.player.getBlockPos();
        int r = range.get();

        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    BlockPos pos = playerPos.add(x, y, z);
                    HoleType type = checkHole(pos);
                    if (type != null) holes.put(pos, type);
                }
            }
        }
    }

    private HoleType checkHole(BlockPos pos) {
        if (mc.world == null) return null;

        // Vị trí này phải là air (2 block cao)
        if (!mc.world.getBlockState(pos).isAir()) return null;
        if (!mc.world.getBlockState(pos.up()).isAir()) return null;

        // Check 5 mặt: down, north, south, east, west
        BlockPos[] neighbors = {
            pos.down(),
            pos.north(), pos.south(),
            pos.east(),  pos.west()
        };

        boolean allBedrock  = true;
        boolean anyUnsafe   = false;

        for (BlockPos n : neighbors) {
            BlockState state = mc.world.getBlockState(n);
            if (state.getBlock() == Blocks.BEDROCK) {
                // ok
            } else if (state.getBlock() == Blocks.OBSIDIAN
                    || state.getBlock() == Blocks.CRYING_OBSIDIAN) {
                allBedrock = false;
            } else if (!state.isAir()) {
                allBedrock = false;
                anyUnsafe  = true;
            } else {
                return null; // mặt là air → không phải hole
            }
        }

        if (allBedrock)  return HoleType.SAFE;
        if (!anyUnsafe)  return HoleType.PARTIAL;
        return HoleType.UNSAFE;
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null) return;

        for (Map.Entry<BlockPos, HoleType> entry : holes.entrySet()) {
            BlockPos pos   = entry.getKey();
            HoleType type  = entry.getValue();

            if (type == HoleType.SAFE    && !showSafe.get())    continue;
            if (type == HoleType.PARTIAL && !showPartial.get()) continue;
            if (type == HoleType.UNSAFE  && !showUnsafe.get())  continue;

            SettingColor fill = switch (type) {
                case SAFE    -> safeColor.get();
                case PARTIAL -> partialColor.get();
                case UNSAFE  -> unsafeColor.get();
            };
            SettingColor outline = new SettingColor(fill.r, fill.g, fill.b, 255);

            // Vẽ floor của hole
            event.renderer.box(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1, pos.getY() + 0.05, pos.getZ() + 1,
                fill, outline, ShapeMode.Both, 0);

            // Vẽ mặt trên (nắp) nếu bật
            if (fillTop.get()) {
                event.renderer.box(
                    pos.getX(), pos.getY() + 1.95, pos.getZ(),
                    pos.getX() + 1, pos.getY() + 2, pos.getZ() + 1,
                    new SettingColor(fill.r, fill.g, fill.b, 60),
                    outline, ShapeMode.Both, 0);
            }
        }
    }

    public Map<BlockPos, HoleType> getHoles() { return holes; }
  }
