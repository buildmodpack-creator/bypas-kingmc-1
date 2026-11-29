package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.ChunkPos;

import java.util.*;

/**
 * PrimeChunkFinder — tìm prime chunk (chunk đặc biệt trong Minecraft).
 *
 * Prime chunk là các chunk có tọa độ chia hết cho 16 theo cả 2 chiều X và Z:
 * chunkX % 16 == 0 && chunkZ % 16 == 0
 *
 * Lý do quan trọng:
 * - Prime chunk được load/unload theo pattern riêng
 * - Nhiều người chơi kinh nghiệm giấu base gần prime chunk vì nó
 *   ít bị scan hơn và dễ nhớ tọa độ
 * - Prime chunk thường có mob spawning rate khác
 * - Dùng để tìm chunk đáng ngờ trong vùng lân cận
 *
 * Tính năng:
 * - Highlight prime chunk xung quanh
 * - Score kết hợp với BaseFinder nếu cùng bật
 * - Hiện tọa độ chunk trong chat
 * - Filter theo khoảng cách
 */
public class PrimeChunkFinder extends Module {

    private final SettingGroup sg        = settings.getDefaultGroup();
    private final SettingGroup sgDisplay = settings.createGroup("Display");

    private final Setting<Integer> radius = sg.add(new IntSetting.Builder()
        .name("chunk-radius").defaultValue(16).min(1).sliderMax(64).build());

    private final Setting<Integer> scanInterval = sg.add(new IntSetting.Builder()
        .name("scan-interval-ticks").defaultValue(60).min(10).sliderMax(200).build());

    private final Setting<Boolean> chatNotify = sg.add(new BoolSetting.Builder()
        .name("chat-notify").description("In prime chunk gần nhất vào chat.")
        .defaultValue(true).build());

    private final Setting<Boolean> combineBaseFinder = sg.add(new BoolSetting.Builder()
        .name("combine-base-finder")
        .description("Highlight đặc biệt khi prime chunk trùng với base finder.")
        .defaultValue(true).build());

    private final Setting<SettingColor> primeColor = sgDisplay.add(new ColorSetting.Builder()
        .name("prime-color").defaultValue(new SettingColor(0, 150, 255, 40)).build());

    private final Setting<SettingColor> primeOutline = sgDisplay.add(new ColorSetting.Builder()
        .name("prime-outline").defaultValue(new SettingColor(0, 150, 255, 200)).build());

    private final Setting<SettingColor> hotColor = sgDisplay.add(new ColorSetting.Builder()
        .name("hot-color").description("Màu khi prime chunk trùng base finder.")
        .defaultValue(new SettingColor(255, 0, 255, 60)).build());

    private final Setting<SettingColor> hotOutline = sgDisplay.add(new ColorSetting.Builder()
        .name("hot-outline").defaultValue(new SettingColor(255, 0, 255, 255)).build());

    private final Setting<Boolean> showCoords = sgDisplay.add(new BoolSetting.Builder()
        .name("show-coords").description("Hiện tọa độ chunk trên màn hình.")
        .defaultValue(false).build());

    private final List<ChunkPos> primeChunks = new ArrayList<>();
    private ChunkPos closestPrime = null;
    private int tick = 0;

    public PrimeChunkFinder() {
        super(KingMCCategory.CATEGORY, "prime-chunk-finder",
              "Tìm prime chunk (chunkX%16==0 && chunkZ%16==0) xung quanh.");
    }

    @Override
    public void onDeactivate() { primeChunks.clear(); closestPrime = null; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++tick < scanInterval.get()) return;
        tick = 0;

        primeChunks.clear();
        ChunkPos center = mc.player.getChunkPos();
        int r = radius.get();

        ChunkPos nearest = null;
        double nearestDist = Double.MAX_VALUE;

        for (int dx = -r; dx <= r; dx++) {
            for (int dz = -r; dz <= r; dz++) {
                int cx = center.x + dx;
                int cz = center.z + dz;
                if (cx % 16 == 0 && cz % 16 == 0) {
                    ChunkPos cp = new ChunkPos(cx, cz);
                    primeChunks.add(cp);

                    // Tính khoảng cách tới center của chunk
                    double dist = Math.sqrt(
                        Math.pow(cp.getCenterX() - mc.player.getX(), 2) +
                        Math.pow(cp.getCenterZ() - mc.player.getZ(), 2));

                    if (dist < nearestDist) {
                        nearestDist = dist;
                        nearest = cp;
                    }
                }
            }
        }

        closestPrime = nearest;

        // Chat notify chunk gần nhất
        if (chatNotify.get() && nearest != null && mc.player != null) {
            mc.player.sendMessage(net.minecraft.text.Text.literal(
                "[PrimeChunk] Gần nhất: §b(" + nearest.x + ", " + nearest.z + ")§r" +
                " §7→ §f" + (int)nearestDist + " blocks"), true);
        }
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;

        // Lấy base finder data nếu bật
        Set<ChunkPos> baseFlaggedChunks = new HashSet<>();
        if (combineBaseFinder.get()) {
            var baseFinder = meteordevelopment.meteorclient.systems.modules.Modules
                .get().get(BaseFinder.class);
            if (baseFinder != null && baseFinder.isActive()) {
                baseFlaggedChunks.addAll(baseFinder.getFlagged().keySet());
            }
        }

        for (ChunkPos cp : primeChunks) {
            boolean isHot = baseFlaggedChunks.contains(cp);

            SettingColor fill    = isHot ? hotColor.get()    : primeColor.get();
            SettingColor outline = isHot ? hotOutline.get()  : primeOutline.get();

            int y = mc.player.getBlockY();

            // Vẽ cột xuyên suốt
            event.renderer.box(
                cp.getStartX(), -64, cp.getStartZ(),
                cp.getEndX() + 1, 320, cp.getEndZ() + 1,
                fill, outline, ShapeMode.Lines, 0);

            // Vẽ platform ở độ cao người chơi
            event.renderer.box(
                cp.getStartX(), y - 1, cp.getStartZ(),
                cp.getEndX() + 1, y, cp.getEndZ() + 1,
                new SettingColor(fill.r, fill.g, fill.b, 80),
                outline, ShapeMode.Both, 0);

            // Center marker
            int cx = cp.getCenterX();
            int cz = cp.getCenterZ();
            event.renderer.box(
                cx - 1, y, cz - 1,
                cx + 1, y + 0.1, cz + 1,
                new SettingColor(fill.r, fill.g, fill.b, 200),
                outline, ShapeMode.Both, 0);
        }
    }

    public List<ChunkPos> getPrimeChunks() { return primeChunks; }
    public ChunkPos getClosest() { return closestPrime; }
  }
