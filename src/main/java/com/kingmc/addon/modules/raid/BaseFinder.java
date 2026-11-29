package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.entity.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public class BaseFinder extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> radius = sg.add(new IntSetting.Builder()
        .name("chunk-radius").defaultValue(10).min(1).sliderMax(32).build());

    private final Setting<Integer> threshold = sg.add(new IntSetting.Builder()
        .name("score-threshold").defaultValue(25).min(1).sliderMax(500).build());

    private final Setting<Boolean> showScore = sg.add(new BoolSetting.Builder()
        .name("show-score").defaultValue(true).build());

    private final Setting<Boolean> showBeacon = sg.add(new BoolSetting.Builder()
        .name("highlight-beacon").defaultValue(true).build());

    private final Setting<SettingColor> baseColor = sg.add(new ColorSetting.Builder()
        .name("base-color").defaultValue(new SettingColor(255, 50, 50, 40)).build());

    private final Setting<SettingColor> beaconColor = sg.add(new ColorSetting.Builder()
        .name("beacon-color").defaultValue(new SettingColor(255, 215, 0, 200)).build());

    private final Map<ChunkPos, Integer>  flagged = new LinkedHashMap<>();
    private final List<BlockPos>          beacons = new ArrayList<>();
    private int tick = 0;

    public BaseFinder() {
        super(KingMCCategory.CATEGORY, "base-finder",
              "Dò base người chơi theo score container/beacon.");
    }

    @Override
    public void onDeactivate() { flagged.clear(); beacons.clear(); }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++tick < 100) return;
        tick = 0;

        flagged.clear(); beacons.clear();
        ChunkPos center = mc.player.getChunkPos();

        for (int dx = -radius.get(); dx <= radius.get(); dx++) {
            for (int dz = -radius.get(); dz <= radius.get(); dz++) {
                ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                WorldChunk chunk = mc.world.getChunk(cp.x, cp.z);
                if (chunk.isEmpty()) continue;

                int score = 0;
                for (Map.Entry<BlockPos, BlockEntity> e : chunk.getBlockEntities().entrySet()) {
                    BlockEntity be = e.getValue();
                    if (be instanceof ChestBlockEntity || be instanceof TrappedChestBlockEntity) score += 5;
                    else if (be instanceof ShulkerBoxBlockEntity)   score += 10;
                    else if (be instanceof BarrelBlockEntity)       score += 4;
                    else if (be instanceof HopperBlockEntity)       score += 3;
                    else if (be instanceof FurnaceBlockEntity || be instanceof BlastFurnaceBlockEntity) score += 2;
                    else if (be instanceof BeaconBlockEntity)       { score += 20; beacons.add(e.getKey()); }
                    else if (be instanceof MobSpawnerBlockEntity)   score += 8;
                    else if (be instanceof EnchantingTableBlockEntity) score += 3;
                    else if (be instanceof AnvilBlockEntity)        score += 2;
                }
                if (score >= threshold.get()) flagged.put(cp, score);
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        for (Map.Entry<ChunkPos, Integer> entry : flagged.entrySet()) {
            ChunkPos cp = entry.getKey();
            SettingColor outline = new SettingColor(255, 50, 50, 230);
            event.renderer.box(cp.getStartX(), -64, cp.getStartZ(),
                cp.getEndX()+1, 320, cp.getEndZ()+1,
                baseColor.get(), outline, ShapeMode.Both, 0);
        }

        if (showBeacon.get()) {
            for (BlockPos pos : beacons) {
                SettingColor outline = new SettingColor(255, 215, 0, 255);
                event.renderer.box(pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX()+1, pos.getY()+1, pos.getZ()+1,
                    beaconColor.get(), outline, ShapeMode.Both, 0);
            }
        }
    }

    public Map<ChunkPos, Integer> getFlagged() { return flagged; }
  }
