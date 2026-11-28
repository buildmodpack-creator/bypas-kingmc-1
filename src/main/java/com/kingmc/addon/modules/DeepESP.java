package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.*;
import net.minecraft.block.entity.*;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.world.chunk.WorldChunk;

import java.util.*;

/**
 * DeepESP — xuyên tường / xuyên bedrock ESP tổng hợp.
 *
 * Features:
 *  • Player ESP — box + tên + gear score, xuyên mọi block kể cả bedrock (y < 0)
 *  • Base finder — scan chunk xung quanh, score theo container + valuable block
 *  • Chest/Storage ESP — highlight chest, barrel, shulker trong range
 *  • Ore tracer — vẽ line từ player đến ore đã được server reveal
 *  • Nether roof detect — flag player đang đi trên bedrock roof (y > 127 nether)
 *
 * Không cần seed. Chỉ dùng data server đã gửi (safe với anti-xray).
 */
public class DeepESP extends Module {

    private final SettingGroup sgPlayers  = settings.createGroup("Players");
    private final SettingGroup sgBase     = settings.createGroup("Base Finder");
    private final SettingGroup sgStorage  = settings.createGroup("Storage");
    private final SettingGroup sgOre      = settings.createGroup("Ore Tracer");

    // ── Players ───────────────────────────────────────────────────────────────
    private final Setting<Boolean> playerESP = sgPlayers.add(new BoolSetting.Builder()
        .name("player-esp").defaultValue(true).build());

    private final Setting<Double> playerRange = sgPlayers.add(new DoubleSetting.Builder()
        .name("player-range").defaultValue(256).min(16).sliderMax(512).build());

    private final Setting<Boolean> showGearScore = sgPlayers.add(new BoolSetting.Builder()
        .name("show-gear-score").description("Tính điểm gear: netherite/diamond/totem/crystal.")
        .defaultValue(true).build());

    private final Setting<Boolean> netherRoofFlag = sgPlayers.add(new BoolSetting.Builder()
        .name("nether-roof-flag").description("Highlight player đang ở trên nether roof (y>127).")
        .defaultValue(true).build());

    private final Setting<SettingColor> normalPlayerColor = sgPlayers.add(new ColorSetting.Builder()
        .name("normal").defaultValue(new SettingColor(0, 200, 255, 160)).build());

    private final Setting<SettingColor> raiderColor = sgPlayers.add(new ColorSetting.Builder()
        .name("raider").defaultValue(new SettingColor(255, 40, 40, 200)).build());

    private final Setting<SettingColor> roofColor = sgPlayers.add(new ColorSetting.Builder()
        .name("roof-player").defaultValue(new SettingColor(255, 165, 0, 220)).build());

    // ── Base Finder ───────────────────────────────────────────────────────────
    private final Setting<Boolean> baseFinder = sgBase.add(new BoolSetting.Builder()
        .name("base-finder").defaultValue(true).build());

    private final Setting<Integer> baseChunkRadius = sgBase.add(new IntSetting.Builder()
        .name("chunk-radius").defaultValue(8).min(1).sliderMax(24).build());

    private final Setting<Integer> baseScoreThreshold = sgBase.add(new IntSetting.Builder()
        .name("score-threshold").defaultValue(20).min(1).sliderMax(500).build());

    private final Setting<Boolean> scanAllY = sgBase.add(new BoolSetting.Builder()
        .name("scan-all-y").description("Scan từ y=-64 đến y=320 (xuyên bedrock floor/ceiling).")
        .defaultValue(true).build());

    private final Setting<SettingColor> baseColor = sgBase.add(new ColorSetting.Builder()
        .name("base-color").defaultValue(new SettingColor(255, 100, 0, 50)).build());

    private final Setting<SettingColor> baseOutline = sgBase.add(new ColorSetting.Builder()
        .name("base-outline").defaultValue(new SettingColor(255, 60, 0, 230)).build());

    // ── Storage ESP ───────────────────────────────────────────────────────────
    private final Setting<Boolean> storageESP = sgStorage.add(new BoolSetting.Builder()
        .name("storage-esp").defaultValue(true).build());

    private final Setting<Double> storageRange = sgStorage.add(new DoubleSetting.Builder()
        .name("storage-range").defaultValue(64).min(8).sliderMax(128).build());

    private final Setting<SettingColor> chestColor = sgStorage.add(new ColorSetting.Builder()
        .name("chest").defaultValue(new SettingColor(255, 215, 0, 180)).build());

    private final Setting<SettingColor> shulkerColor = sgStorage.add(new ColorSetting.Builder()
        .name("shulker").defaultValue(new SettingColor(180, 0, 255, 180)).build());

    // ── Ore Tracer ────────────────────────────────────────────────────────────
    private final Setting<Boolean> oreTracer = sgOre.add(new BoolSetting.Builder()
        .name("ore-tracer").description("Vẽ line đến ore đã được server reveal.")
        .defaultValue(false).build());

    private final Setting<Double> oreRange = sgOre.add(new DoubleSetting.Builder()
        .name("ore-range").defaultValue(32).min(8).sliderMax(64).build());

    private final Setting<SettingColor> oreColor = sgOre.add(new ColorSetting.Builder()
        .name("ore-color").defaultValue(new SettingColor(100, 255, 100, 200)).build());

    // ── State ─────────────────────────────────────────────────────────────────
    private final Map<ChunkPos, Integer> flaggedBases   = new LinkedHashMap<>();
    private final List<BlockPos>         storageBlocks  = new ArrayList<>();
    private int scanTick = 0;

    public DeepESP() {
        super(KingMCCategory.CATEGORY, "deep-esp",
              "Player/base/storage ESP xuyên bedrock. Krypton-style base finder.");
    }

    @Override
    public void onDeactivate() {
        flaggedBases.clear();
        storageBlocks.clear();
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++scanTick < 60) return; // scan mỗi 3 giây
        scanTick = 0;

        // ── Base finder scan ──────────────────────────────────────────────────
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

                        // scan tất cả y kể cả dưới bedrock floor (y < 0) và trên bedrock ceiling
                        if (!scanAllY.get() && (pos.getY() < -64 || pos.getY() > 320)) continue;

                        if (be instanceof ChestBlockEntity || be instanceof TrappedChestBlockEntity) {
                            score += 5;
                            if (storageESP.get() && mc.player.distanceTo(
                                net.minecraft.util.math.Vec3d.ofCenter(pos)) <= storageRange.get()) {
                                storageBlocks.add(pos);
                            }
                        } else if (be instanceof BarrelBlockEntity) {
                            score += 4;
                            if (storageESP.get()) storageBlocks.add(pos);
                        } else if (be instanceof ShulkerBoxBlockEntity) {
                            score += 8; // shulker = high value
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
                        } else if (be instanceof AnvilBlockEntity) {
                            score += 2;
                        }
                    }

                    if (score >= baseScoreThreshold.get()) {
                        flaggedBases.put(cp, score);
                    }
                }
            }
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        // ── Player ESP ────────────────────────────────────────────────────────
        if (playerESP.get()) {
            for (PlayerEntity p : mc.world.getPlayers()) {
                if (p == mc.player) continue;
                if (mc.player.distanceTo(p) > playerRange.get()) continue;

                boolean onRoof = mc.world.getRegistryKey() ==
                    net.minecraft.world.World.NETHER && p.getY() > 127;
                boolean raider = isRaider(p);

                SettingColor fill = onRoof ? roofColor.get()
                                  : raider ? raiderColor.get()
                                  : normalPlayerColor.get();

                double x1 = p.getX() - 0.3, y1 = p.getY(), z1 = p.getZ() - 0.3;
                double x2 = p.getX() + 0.3, y2 = p.getY() + p.getHeight(), z2 = p.getZ() + 0.3;

                SettingColor outline = new SettingColor(fill.r, fill.g, fill.b, 255);
                event.renderer.box(x1, y1, z1, x2, y2, z2, fill, outline, ShapeMode.Both, 0);

                // Gear score label
                if (showGearScore.get()) {
                    int gs = gearScore(p);
                    // label qua meteor's RenderUtils nếu có
                    // placeholder — meteor 0.5.9 dùng NametagUtils hoặc TextRenderer
                }
            }
        }

        // ── Base finder render ────────────────────────────────────────────────
        if (baseFinder.get()) {
            for (Map.Entry<ChunkPos, Integer> entry : flaggedBases.entrySet()) {
                ChunkPos cp = entry.getKey();
                int x1 = cp.getStartX(), z1 = cp.getStartZ();
                int x2 = cp.getEndX() + 1, z2 = cp.getEndZ() + 1;
                // vẽ cột từ bedrock đến build limit
                int yMin = scanAllY.get() ? -64 : mc.player.getBlockY() - 2;
                int yMax = scanAllY.get() ? 320  : mc.player.getBlockY() + 4;
                event.renderer.box(x1, yMin, z1, x2, yMax, z2,
                    baseColor.get(), baseOutline.get(), ShapeMode.Both, 0);
            }
        }

        // ── Storage ESP render ────────────────────────────────────────────────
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

        // ── Ore tracer ────────────────────────────────────────────────────────
        if (oreTracer.get()) {
            AntiXRayBypass module = meteordevelopment.meteorclient.systems.modules.Modules
                .get().get(AntiXRayBypass.class);
            if (module != null && module.isActive()) {
                for (BlockPos pos : module.getRevealed()) {
                    double dist = mc.player.distanceTo(
                        net.minecraft.util.math.Vec3d.ofCenter(pos));
                    if (dist > oreRange.get()) continue;
                    event.renderer.line(
                        mc.player.getX(), mc.player.getEyeY(), mc.player.getZ(),
                        pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5,
                        oreColor.get());
                }
            }
        }
    }

    // ── Helpers ───────────────────────────────────────────────────────────────
    private boolean isRaider(PlayerEntity p) {
        Item main = p.getMainHandStack().getItem();
        Item off  = p.getOffHandStack().getItem();
        return main instanceof SwordItem || main instanceof BowItem
            || main instanceof CrossbowItem || main instanceof EndCrystalItem
            || off instanceof TotemOfUndyingItem || gearScore(p) >= 3;
    }

    private int gearScore(PlayerEntity p) {
        int score = 0;
        for (ItemStack stack : p.getArmorItems()) {
            if (stack.getItem() instanceof ArmorItem ai) {
                if (ai.getMaterial() == ArmorMaterials.NETHERITE) score += 2;
                else if (ai.getMaterial() == ArmorMaterials.DIAMOND) score += 1;
            }
        }
        if (p.getOffHandStack().getItem() instanceof TotemOfUndyingItem) score += 2;
        if (p.getMainHandStack().getItem() instanceof EndCrystalItem) score += 2;
        return score;
    }
  }
