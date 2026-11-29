package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.s2c.play.ChunkDataS2CPacket;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;

import java.util.*;

public class SeedCracker extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> logStructures = sgGeneral.add(new BoolSetting.Builder()
        .name("log-structures").defaultValue(true).build());

    private final Setting<Boolean> chatOutput = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-output").defaultValue(true).build());

    private final List<String> collectedData = new ArrayList<>();
    private final Set<ChunkPos> processedChunks = new HashSet<>();
    private int tick = 0;

    public SeedCracker() {
        super(KingMCCategory.CATEGORY, "seed-cracker",
              "Thu thập chunk data để crack world seed.");
    }

    @Override
    public void onActivate() {
        collectedData.clear();
        processedChunks.clear();
        if (mc.player != null) {
            mc.player.sendMessage(net.minecraft.text.Text.literal(
                "[SeedCracker] Bắt đầu thu thập. Di chuyển quanh map."), false);
        }
    }

    @Override
    public void onDeactivate() { exportData(); }

    @EventHandler
    private void onChunkData(PacketEvent.Receive event) {
        if (!(event.packet instanceof ChunkDataS2CPacket pkt)) return;
        ChunkPos cp = new ChunkPos(pkt.getChunkX(), pkt.getChunkZ());
        if (processedChunks.contains(cp)) return;
        processedChunks.add(cp);
        if (mc.world == null) return;
        if (logStructures.get()) scanChunkForStructures(cp);
    }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.world == null || mc.player == null) return;
        if (++tick < 200) return;
        tick = 0;
        if (chatOutput.get() && !collectedData.isEmpty()) {
            mc.player.sendMessage(net.minecraft.text.Text.literal(
                "[SeedCracker] " + collectedData.size() + " points, " +
                processedChunks.size() + " chunks."), false);
        }
    }

    private void scanChunkForStructures(ChunkPos cp) {
        if (mc.world == null) return;
        for (int x = cp.getStartX(); x <= cp.getEndX(); x += 4) {
            for (int z = cp.getStartZ(); z <= cp.getEndZ(); z += 4) {
                for (int y = -64; y <= 100; y += 4) {
                    var state = mc.world.getBlockState(new BlockPos(x, y, z));
                    var id = net.minecraft.registry.Registries.BLOCK
                        .getId(state.getBlock()).toString();
                    if (id.contains("mossy_cobblestone") || id.contains("spawner")
                     || id.contains("end_portal")) {
                        collectedData.add("STRUCTURE:" + x + "," + y + "," + z + ":" + id);
                    }
                }
            }
        }
    }

    private void exportData() {
        if (collectedData.isEmpty()) return;
        StringBuilder sb = new StringBuilder();
        sb.append("=== SeedCracker Export ===\n");
        sb.append("Chunks: ").append(processedChunks.size()).append("\n");
        for (String d : collectedData) sb.append(d).append("\n");
        meteordevelopment.meteorclient.MeteorClient.LOG.info(sb.toString());
        if (mc.player != null) {
            mc.player.sendMessage(net.minecraft.text.Text.literal(
                "[SeedCracker] Done. Paste vào: seedcracker.heuristicsoftware.com"), false);
        }
    }
}
