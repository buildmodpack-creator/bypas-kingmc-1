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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

public class DeepESP extends Module {

    private final SettingGroup sgPlayers = settings.createGroup("Players");
    private final SettingGroup sgBase    = settings.createGroup("Base Finder");
    private final SettingGroup sgStorage = settings.createGroup("Storage");

    private final Setting<Boolean> playerESP = sgPlayers.add(new BoolSetting.Builder()
        .name("player-esp").defaultValue(true).build());

    private final Setting<Double> playerRange = sgPlayers.add(new DoubleSetting.Builder()
        .name("player-range").defaultValue(256).min(16).sliderMax(512).build());

    private final Setting<Boolean> netherRoofFlag = sgPlayers.add(new BoolSetting.Builder()
        .name("nether-roof-flag").defaultValue(true).build());

    private final Setting<SettingColor> normalColor = sgPlayers.add(new ColorSetting.Builder()
        .name("normal").defaultValue(new SettingColor(0, 200, 255, 160)).build());

    private final Setting<SettingColor> raiderColor = sgPlayers.add(new ColorSetting.Builder()
        .name("raider").defaultValue(new SettingColor(255, 40, 40, 200)).build());

    private final Setting<SettingColor> roofColor = sgPlayers.add(new ColorSetting.Builder()
        .name("roof-player").defaultValue(new SettingColor(255, 165, 0, 220)).build());

    private final Setting<Boolean> baseFinder = sgBase.add(new BoolSetting.Builder()
        .name("base-finder").defaultValue(true).build());

    private final Setting<Integer> baseChunkRadius = sgBase.add(new IntSetting.Builder()
        .name("chunk-radius").defaultValue(8).min(1).sliderMax(24).build());

    private final Setting<Integer> baseScoreThreshold = sgBase.add(new IntSetting.Builder()
        .name("score-threshold").defaultValue(20).min(1).sliderMax(500).build());

    private final Setting<SettingColor> baseColor = sgBase.add(new ColorSetting.Builder()
        .name("base-color").defaultValue(new SettingColor(255, 100, 0, 50)).build());

    private final Setting<SettingColor> baseOutline = sgBase.add(new ColorSetting.Builder()
        .name("base-outline").defaultValue(new SettingColor(255, 60, 0, 230)).build());

    private final Setting<Boolean> storageESP = sgStorage.add(new BoolSetting.Builder()
        .name("storage-esp").defaultValue(true).build());

    private final Setting<Double> storageRange = sgStorage.add(new DoubleSetting.Builder()
        .name("storage-range").defaultValue(64).min(8).sliderMax(128).build());

    private final Setting<SettingColor> chestColor = sgStorage.add(new ColorSetting.Builder()
        .name("chest").defaultValue(new SettingColor(255, 215, 0, 180)).build());

    private final Setting<SettingColor> shulkerColor = sgStorage.add(new ColorSetting.Builder()
        .name("shulker").defaultValue(new SettingColor(180, 0, 255, 180)).build());

    private final Map<ChunkPos, Integer> flaggedBases  = new LinkedHashMap<>();
    private final List<BlockPos>         storageBlocks = new ArrayList<>();
    private int scanTick = 0;

    public DeepESP() {
        super(KingMCCategory.CATEGORY, "deep-esp",
              "Player/base/storage ESP xuyên bedrock. Base finder nâng cao.");
    }

    @Override
    public void onDeactivate() {
        flaggedBases.clear();
        storageBlocks.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++scanTick < 60) return;
        scanTick = 0;

        if (baseFinder.get()) {
            flaggedBases.clear();
            storageBlocks.clear();
            ChunkPos center = mc.player.getChunkPos();

            for (int dx = -baseChunkRadius.get(); dx <= baseChunkRadius.get(); dx++) {
                for (int dz = -baseChunkRadius.get(); dz <= baseChunkRadius.get(); dz++) {
                    ChunkPos cp = new ChunkPos(center.x + dx, center.z + dz);
                    WorldChunk chunk = mc.world.getChunk(cp.x, cp.z);
                    if (chunk.isEmpty()) continue;

                    int score = 0;
                    for (Map.Entry<BlockPos, BlockEntity> entry : chunk.getBlockEntities().entrySet()) {
                        BlockPos pos = entry.getKey();
                        BlockEntity be = entry.getValue();

                        if (be instanceof ChestBlockEntity || be instanceof TrappedChestBlockEntity) {
                            score += 5;
                            if (storageESP.get()) {
                                double dist = mc.player.getPos().distanceTo(
                                    new Vec3d(pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5));
                                if (dist <= storageRange.get()) storageBlocks.add(pos);
                            }
                        } else if (be instanceof BarrelBlockEntity) {
                            score += 4;
                            if (storageESP.get()) storageBlocks.add(pos);
                        } else if (be instanceof ShulkerBoxBlockEntity) {
                            score += 8;
                            if (storageESP.get()) storageBlocks.add(pos);
                        } else if (be instanceof FurnaceBlockEntity
                                || be instanceof BlastFurnaceBlockEntity
                                || be instanceof SmokerBlockEntity) {
                            score += 2;
                        } else if (be instanceof HopperBlockEntity) {
                            score += 3;
                        } else if (be instanceof BeaconBlockEntity) {
                            score += 15;
                        } else if (be instanceof MobSpawnerBlockEntity) {
                            score += 6;
                        } else if (be instanceof EnchantingTableBlockEntity) {
                            score += 2;
                        }
                    }

                    if (score >= baseScoreThreshold.get()) flaggedBases.put(cp, score);
                }
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        if (playerESP.get()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                if (mc.player.distanceTo(p) > playerRange.get()) continue;

                boolean onRoof = mc.world.getRegistryKey() ==
                    net.minecraft.world.World.NETHER && p.getY() > 127;
                boolean raider = isRaider(p);

                SettingColor fill = onRoof ? roofColor.get()
                                  : raider ? raiderColor.get()
                                  : normalColor.get();
                SettingColor outline = new SettingColor(fill.r, fill.g, fill.b, 255);

                double x1 = p.getX() - 0.3, y1 = p.getY(), z1 = p.getZ() - 0.3;
                double x2 = p.getX() + 0.3, y2 = p.getY() + p.getHeight(), z2 = p.getZ() + 0.3;
                event.renderer.box(x1, y1, z1, x2, y2, z2, fill, outline, ShapeMode.Both, 0);
            }
        }

        if (baseFinder.get()) {
            for (Map.Entry<ChunkPos, Integer> entry : flaggedBases.entrySet()) {
                ChunkPos cp = entry.getKey();
                event.renderer.box(
                    cp.getStartX(), -64, cp.getStartZ(),
                    cp.getEndX() + 1, 320, cp.getEndZ() + 1,
                    baseColor.get(), baseOutline.get(), ShapeMode.Both, 0);
            }
        }

        if (storageESP.get()) {
            for (BlockPos pos : storageBlocks) {
                BlockEntity be = mc.world.getBlockEntity(pos);
                if (be == null) continue;
                SettingColor fill = (be instanceof ShulkerBoxBlockEntity)
                    ? shulkerColor.get() : chestColor.get();
                SettingColor outline = new SettingColor(fill.r, fill.g, fill.b, 255);
                event.renderer.box(
                    pos.getX(), pos.getY(), pos.getZ(),
                    pos.getX() + 1, pos.getY() + 1, pos.getZ() + 1,
                    fill, outline, ShapeMode.Both, 0);
            }
        }
    }

    private boolean isRaider(PlayerEntity p) {
        Item main = p.getMainHandStack().getItem();
        Item off  = p.getOffHandStack().getItem();
        return main instanceof SwordItem || main instanceof BowItem
            || main instanceof CrossbowItem || main instanceof EndCrystalItem
            || isTotem(off) || isHeavyArmor(p);
    }

    private boolean isTotem(Item item) {
        return Registries.ITEM.getId(item).toString().equals("minecraft:totem_of_undying");
    }

    private boolean isHeavyArmor(PlayerEntity p) {
        int score = 0;
        for (ItemStack stack : p.getArmorItems()) {
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            if (id.startsWith("minecraft:netherite_")) score += 2;
            else if (id.startsWith("minecraft:diamond_")) score++;
        }
        return score >= 4;
    }
}
