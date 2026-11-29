package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.entity.MobSpawnerBlockEntity;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

/**
 * SpawnerESP — phân biệt spawner tự nhiên vs spawner do người chơi đặt.
 *
 * Logic phân biệt:
 * - Spawner tự nhiên: xuất hiện trong dungeon (y < 60), xung quanh có cobblestone/mossy
 * - Spawner player-placed: y cao hơn, xung quanh không có block dungeon tự nhiên,
 *   hoặc nằm trong chunk có nhiều container (base)
 */
public class SpawnerESP extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors  = settings.createGroup("Colors");

    private final Setting<Boolean> showPlayerPlaced = sgGeneral.add(new BoolSetting.Builder()
        .name("show-player-placed").description("Highlight spawner do người chơi đặt.")
        .defaultValue(true).build());

    private final Setting<Boolean> showNatural = sgGeneral.add(new BoolSetting.Builder()
        .name("show-natural").description("Highlight spawner tự nhiên (dungeon, mineshaft).")
        .defaultValue(false).build());

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").defaultValue(128).min(16).sliderMax(256).build());

    private final Setting<Integer> scanInterval = sgGeneral.add(new IntSetting.Builder()
        .name("scan-interval-ticks").defaultValue(80).min(20).sliderMax(200).build());

    private final Setting<SettingColor> playerColor = sgColors.add(new ColorSetting.Builder()
        .name("player-spawner").defaultValue(new SettingColor(255, 0, 0, 200)).build());

    private final Setting<SettingColor> naturalColor = sgColors.add(new ColorSetting.Builder()
        .name("natural-spawner").defaultValue(new SettingColor(0, 255, 100, 150)).build());

    private final Map<BlockPos, Boolean> spawners = new LinkedHashMap<>(); // true = player placed
    private int tick = 0;

    public SpawnerESP() {
        super(KingMCCategory.CATEGORY, "spawner-esp",
              "Dò spawner — phân biệt spawner tự nhiên và spawner người chơi đặt.");
    }

    @Override
    public void onDeactivate() { spawners.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++tick < scanInterval.get()) return;
        tick = 0;

        spawners.clear();
        ChunkPos center = mc.player.getChunkPos();

        for (int dx = -6; dx <= 6; dx++) {
            for (int dz = -6; dz <= 6; dz++) {
                WorldChunk chunk = mc.world.getChunk(center.x + dx, center.z + dz);
                if (chunk.isEmpty()) continue;

                for (Map.Entry<BlockPos, net.minecraft.block.entity.BlockEntity> entry
                        : chunk.getBlockEntities().entrySet()) {
                    if (!(entry.getValue() instanceof MobSpawnerBlockEntity)) continue;
                    BlockPos pos = entry.getKey();
                    double dist = mc.player.getPos().distanceTo(
                        new net.minecraft.util.math.Vec3d(pos.getX(), pos.getY(), pos.getZ()));
                    if (dist > range.get()) continue;
                    spawners.put(pos, isPlayerPlaced(pos));
                }
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null) return;
        for (Map.Entry<BlockPos, Boolean> entry : spawners.entrySet()) {
            boolean playerPlaced = entry.getValue();
            if (playerPlaced && !showPlayerPlaced.get()) continue;
            if (!playerPlaced && !showNatural.get()) continue;

            BlockPos pos = entry.getKey();
            SettingColor fill = playerPlaced ? playerColor.get() : naturalColor.get();
            SettingColor outline = new SettingColor(fill.r, fill.g, fill.b, 255);
            event.renderer.box(
                pos.getX(), pos.getY(), pos.getZ(),
                pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1,
                fill, outline, ShapeMode.Both, 0);
        }
    }

    private boolean isPlayerPlaced(BlockPos pos) {
        if (mc.world == null) return false;
        // Heuristic 1: y > 50 thường là player placed
        if (pos.getY() > 50) return true;
        // Heuristic 2: check xung quanh không có mossy cobblestone / cobblestone tự nhiên
        int naturalBlocks = 0;
        for (int dx = -2; dx <= 2; dx++) {
            for (int dy = -2; dy <= 2; dy++) {
                for (int dz = -2; dz <= 2; dz++) {
                    var state = mc.world.getBlockState(pos.add(dx, dy, dz));
                    var id = net.minecraft.registry.Registries.BLOCK.getId(state.getBlock()).toString();
                    if (id.contains("mossy") || id.contains("dungeon") ||
                        id.equals("minecraft:cobblestone")) naturalBlocks++;
                }
            }
        }
        return naturalBlocks < 3; // ít block tự nhiên = player placed
    }
  }
