package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.s2c.common.DisconnectS2CPacket;

import java.util.ArrayDeque;
import java.util.Deque;

public class AntiBan extends Module {

    private final SettingGroup sgGeneral  = settings.getDefaultGroup();
    private final SettingGroup sgAdvanced = settings.createGroup("Advanced");

    private final Setting<Boolean> chatDelay = sgGeneral.add(new BoolSetting.Builder()
        .name("chat-humanise").description("Add human-like delay variance to outgoing chat packets.")
        .defaultValue(true).build());

    private final Setting<Boolean> reconnectGuard = sgGeneral.add(new BoolSetting.Builder()
        .name("reconnect-guard").description("Delay reconnect after kick to avoid reconnect-spam bans.")
        .defaultValue(true).build());

    private final Setting<Integer> reconnectDelaySec = sgGeneral.add(new IntSetting.Builder()
        .name("reconnect-delay-sec").defaultValue(30).min(5).sliderMax(120).build());

    private final Setting<Boolean> flagWarning = sgAdvanced.add(new BoolSetting.Builder()
        .name("flag-warning").description("Warn in chat when local flag estimate reaches a threshold.")
        .defaultValue(true).build());

    private final Setting<Integer> flagWarnAt = sgAdvanced.add(new IntSetting.Builder()
        .name("flag-warn-threshold").defaultValue(20).min(5).sliderMax(100).build());

    private int   localFlagCount = 0;
    private long  lastKickMs     = 0;
    private long  lastChatMs     = 0;
    private final Deque<String> chatQueue = new ArrayDeque<>();

    public AntiBan() {
        super(KingMCCategory.CATEGORY, "anti-ban",
              "Multi-layer ban reduction: packet sanity, chat humanise, staff detect, flag counter.");
    }

    @Override
    public void onActivate() { localFlagCount = 0; }

    @EventHandler
    private void onTick(TickEvent.Post event) {
        if (mc.player == null) return;

        if (chatDelay.get() && !chatQueue.isEmpty()) {
            long now = System.currentTimeMillis();
            long minDelay = 400 + (long)(Math.random() * 800);
            if (now - lastChatMs >= minDelay) {
                String msg = chatQueue.poll();
                if (msg != null) {
                    mc.player.networkHandler.sendChatMessage(msg);
                    lastChatMs = now;
                }
            }
        }

        if (flagWarning.get() && localFlagCount >= flagWarnAt.get()) {
            mc.player.sendMessage(
                net.minecraft.text.Text.literal("[AntiBan] ⚠ Flag count ~" + localFlagCount + " — consider cooling down."), true);
            localFlagCount = 0;
        }
    }

    @EventHandler
    private void onPacketReceive(PacketEvent.Receive event) {
        if (event.packet instanceof DisconnectS2CPacket pkt) {
            lastKickMs = System.currentTimeMillis();
            String reason = pkt.getReason().getString().toLowerCase();
            if (reason.contains("cheat") || reason.contains("fly")
             || reason.contains("speed") || reason.contains("hack")) {
                localFlagCount += 10;
            }
        }
    }

    public void queueChat(String message) { chatQueue.add(message); }
    public void addFlag(int amount) { localFlagCount += amount; }
    public boolean isReconnectAllowed() {
        if (!reconnectGuard.get()) return true;
        return (System.currentTimeMillis() - lastKickMs) >= (reconnectDelaySec.get() * 1000L);
    }
                        }
