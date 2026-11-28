package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;

public class FreeCamBypass extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> antiFreeze = sgGeneral.add(new BoolSetting.Builder()
        .name("anti-freeze").defaultValue(true).build());

    private final Setting<Double> driftAmount = sgGeneral.add(new DoubleSetting.Builder()
        .name("drift-amount").defaultValue(0.001).min(0.0001).sliderMax(0.01).build());

    private final Setting<Boolean> keepOriginalPos = sgGeneral.add(new BoolSetting.Builder()
        .name("keep-original-pos").defaultValue(true).build());

    private Vec3d lockedPos = null;
    private int   tickCount = 0;

    public FreeCamBypass() {
        super(KingMCCategory.CATEGORY, "freecam-bypass",
              "Makes freecam undetectable. Sends movement noise, spoof rotation.");
    }

    @Override
    public void onActivate() {
        if (mc.player != null) lockedPos = mc.player.getPos();
    }

    @Override
    public void onDeactivate() {
        lockedPos = null;
        FreeCamBypass.overridePos = false;
        FreeCamBypass.overrideRot = false;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || lockedPos == null) return;
        tickCount++;

        if (keepOriginalPos.get()) {
            double dx = 0, dz = 0;
            if (antiFreeze.get()) {
                double t = tickCount * 0.07;
                dx = Math.sin(t * 1.3) * driftAmount.get();
                dz = Math.cos(t * 0.9) * driftAmount.get();
            }
            FreeCamBypass.spoofX      = lockedPos.x + dx;
            FreeCamBypass.spoofY      = lockedPos.y;
            FreeCamBypass.spoofZ      = lockedPos.z + dz;
            FreeCamBypass.overridePos = true;
        }
    }

    public static boolean overridePos  = false;
    public static boolean overrideRot  = false;
    public static double  spoofX       = 0;
    public static double  spoofY       = 0;
    public static double  spoofZ       = 0;
    public static float   spoofYaw     = 0;
    public static float   spoofPitch   = 0;
}
