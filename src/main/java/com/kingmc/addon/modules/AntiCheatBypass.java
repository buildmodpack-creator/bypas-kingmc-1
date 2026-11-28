package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

public class AntiCheatBypass extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> groundSpoof = sgGeneral.add(new BoolSetting.Builder()
        .name("ground-spoof").description("Always sends onGround=true to bypass fly detections.")
        .defaultValue(true).build());

    private final Setting<Boolean> noFallSpoof = sgGeneral.add(new BoolSetting.Builder()
        .name("no-fall-spoof").description("Prevents fall damage packets from being flagged.")
        .defaultValue(true).build());

    private final Setting<Integer> packetDelay = sgGeneral.add(new IntSetting.Builder()
        .name("packet-delay-ms").description("Milliseconds of jitter added to position packets.")
        .defaultValue(25).min(0).sliderMax(100).build());

    private final Setting<Boolean> timerNorm = sgGeneral.add(new BoolSetting.Builder()
        .name("timer-normalize").description("Keeps timer at exactly 1.0x to avoid timer-based flags.")
        .defaultValue(true).build());

    private long lastPacketMs = 0;

    public AntiCheatBypass() {
        super(KingMCCategory.CATEGORY, "anticheat-bypass",
              "General anti-cheat evasion. Ground spoof, timer, packet jitter.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        AntiCheatBypass.groundSpoofActive = groundSpoof.get();

        if (packetDelay.get() > 0) {
            long now = System.currentTimeMillis();
            if (now - lastPacketMs < packetDelay.get()) {
                AntiCheatBypass.holdPacket = true;
            } else {
                AntiCheatBypass.holdPacket = false;
                lastPacketMs = now;
            }
        }

        if (noFallSpoof.get() && mc.player.fallDistance > 2.5f) {
            mc.player.fallDistance = 0.0f;
        }
    }

    public static boolean groundSpoofActive = false;
    public static boolean holdPacket        = false;
            }
