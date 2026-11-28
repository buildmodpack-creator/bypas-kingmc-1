package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.entity.*;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public class SusChunkFinder extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Integer> chunkRadius = sgGeneral.add(new IntSetting.Builder()
        .name("chunk-radius").defaultValue(6).min(1).sliderMax(20).build());

    private final Setting<Integer> scoreThreshold = sgGeneral.add(new IntSetting.Builder()
        .name("score-threshold").defaultValue(15).min(1).sliderMax(200).build());

    private final Setting<Integer> scanIntervalTicks = sgGeneral.add(new IntSetting.Builder()
        .name("scan-interval-ticks").defaultValue(100).min(20).sliderMax(600).build());

    private final Setting<SettingColor> color = sgGeneral.add(new ColorSetting.Builder()
        .name("highlight-color").defaultValue(new SettingColor(255, 165, 0, 60)).build());

    private final Setting<SettingColor> outlineColor = sgGeneral.add(new ColorSetting.Builder()
        .name("outline-color").defaultValue(new SettingColor(255, 100, 0, 220)).build());

    private final Map<ChunkPos, Integer> flagged = new LinkedHashMap<>();
    private int ticks = 0;

    public SusChunkFinder() {
        super(KingMCCategory.CATEGORY, "sus-chunk-finder",
              "Scores surrounding chunks by container density. Flags potential bases.");
    }

    @Override
    public void onDeactivate() { flagged.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++ticks < scanIntervalTicks.get()) return;
        ticks = 0;
        flagged.clear();
        ChunkPos center = mc.player.getChunkPos();
        for (int dx = -chunkRadius.get(); dx <= chunkRadius.get(); dx++) {
            for (int dz = -chunkRadius.get(); dz <= chunkRadius.get(); dz++) {
                ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                WorldChunk chunk = mc.world.getChunk(cp.x, cp.z);
                if (chunk.isEmpty()) continue;
                int score = scoreChunk(chunk);
                if (score >= scoreThreshold.get()) flagged.put(cp, score);
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null) return;
        for (Map.Entry<ChunkPos, Integer> entry : flagged.entrySet()) {
            ChunkPos cp = entry.getKey();
            int x1 = cp.getStartX(), z1 = cp.getStartZ();
            int x2 = cp.getEndX() + 1, z2 = cp.getEndZ() + 1;
            int y  = mc.player.getBlockY();
            event.renderer.box(x1, y - 1, z1, x2, y + 3, z2, color.get(), outlineColor.get(), ShapeMode.Both, 0);
        }
    }

    private int scoreChunk(WorldChunk chunk) {
        int score = 0;
        for (BlockEntity be : chunk.getBlockEntities().values()) {
            if (be instanceof ChestBlockEntity || be instanceof BarrelBlockEntity
             || be instanceof ShulkerBoxBlockEntity) score += 3;
            else if (be instanceof FurnaceBlockEntity || be instanceof HopperBlockEntity) score += 1;
            else if (be instanceof EnchantingTableBlockEntity) score += 2;
            else if (be instanceof BeaconBlockEntity) score += 10;
            else if (be instanceof MobSpawnerBlockEntity) score += 5;
        }
        return score;
    }
                                           }
