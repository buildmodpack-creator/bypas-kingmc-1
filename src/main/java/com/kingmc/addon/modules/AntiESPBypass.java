package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;

public class AntiESPBypass extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> lookNorm = sgGeneral.add(new BoolSetting.Builder()
        .name("look-normalise").description("Smooths rotation snaps to avoid 'looking through walls' pattern.")
        .defaultValue(true).build());

    private final Setting<Double> maxRotationDelta = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-rotation-delta").description("Maximum degrees per tick allowed before smoothing kicks in.")
        .defaultValue(30.0).min(5.0).sliderMax(90.0).build());

    private float lastYaw   = 0;
    private float lastPitch = 0;

    public AntiESPBypass() {
        super(KingMCCategory.CATEGORY, "anti-esp-bypass",
              "Prevents server-side ESP detection (interaction guard, look normaliser).");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null) return;

        if (lookNorm.get()) {
            float yaw   = mc.player.getYaw();
            float pitch = mc.player.getPitch();
            float dYaw   = Math.abs(yaw - lastYaw);
            float dPitch = Math.abs(pitch - lastPitch);

            if (dYaw > maxRotationDelta.get() || dPitch > maxRotationDelta.get()) {
                AntiESPBypass.clampedYaw   = lastYaw   + Math.signum(yaw   - lastYaw)   * (float)(double) maxRotationDelta.get();
                AntiESPBypass.clampedPitch = lastPitch + Math.signum(pitch - lastPitch) * (float)(double) maxRotationDelta.get();
                AntiESPBypass.overrideRotation = true;
            } else {
                AntiESPBypass.overrideRotation = false;
            }
            lastYaw   = yaw;
            lastPitch = pitch;
        } else {
            AntiESPBypass.overrideRotation = false;
        }
    }

    public static boolean overrideRotation = false;
    public static float   clampedYaw       = 0;
    public static float   clampedPitch     = 0;
}
