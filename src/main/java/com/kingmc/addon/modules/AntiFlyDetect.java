package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

public class AntiFlyDetect extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> fallSimulate = sgGeneral.add(new BoolSetting.Builder()
        .name("fall-simulate").description("Send fake falling Y values to spoof fly detection.")
        .defaultValue(true).build());

    private final Setting<Boolean> speedNorm = sgGeneral.add(new BoolSetting.Builder()
        .name("speed-normalise").description("Cap sent speed to vanilla values to avoid speed flags.")
        .defaultValue(true).build());

    private final Setting<Double> maxHSpeed = sgGeneral.add(new DoubleSetting.Builder()
        .name("max-horizontal-speed").defaultValue(0.286).min(0.1).sliderMax(0.6).build());

    private final Setting<Boolean> airTickReset = sgGeneral.add(new BoolSetting.Builder()
        .name("air-tick-reset").description("Auto descend briefly to reset server-side air tick counter.")
        .defaultValue(true).build());

    private final Setting<Integer> airTickLimit = sgGeneral.add(new IntSetting.Builder()
        .name("air-tick-limit").defaultValue(80).min(10).sliderMax(200).build());

    private int    airTicks       = 0;
    private double simulatedY     = 0;
    private double simulatedVelY  = 0;

    public AntiFlyDetect() {
        super(KingMCCategory.CATEGORY, "anti-fly-detect",
              "Spoofs movement packets to bypass fly/speed anti-cheat.");
    }

    @Override
    public void onActivate() {
        if (mc.player != null) simulatedY = mc.player.getY();
        airTicks = 0;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        boolean onGround = mc.player.isOnGround();
        if (!onGround) { airTicks++; }
        else { airTicks = 0; simulatedVelY = 0; simulatedY = mc.player.getY(); }

        if (airTickReset.get() && airTicks >= airTickLimit.get()) {
            AntiFlyDetect.forceLandFrame = true;
            airTicks = 0;
        } else {
            AntiFlyDetect.forceLandFrame = false;
        }

        if (fallSimulate.get() && !onGround) {
            simulatedVelY -= 0.08;
            simulatedVelY *= 0.98;
            simulatedY    += simulatedVelY;
            AntiFlyDetect.spoofedY    = simulatedY;
            AntiFlyDetect.useSpoofedY = true;
        } else {
            AntiFlyDetect.useSpoofedY = false;
        }

        if (speedNorm.get()) {
            Vec3d vel = mc.player.getVelocity();
            double hSpeed = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
            if (hSpeed > maxHSpeed.get()) {
                double scale = maxHSpeed.get() / hSpeed;
                mc.player.setVelocity(vel.x * scale, vel.y, vel.z * scale);
            }
        }
    }

    public static boolean forceLandFrame = false;
    public static boolean useSpoofedY   = false;
    public static double  spoofedY      = 0;
}
