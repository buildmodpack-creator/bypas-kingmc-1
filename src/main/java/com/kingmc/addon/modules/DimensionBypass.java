package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;

public class DimensionBypass extends Module {

    private final SettingGroup sgOverworld = settings.createGroup("Overworld");
    private final SettingGroup sgNether    = settings.createGroup("Nether");
    private final SettingGroup sgEnd       = settings.createGroup("End");

    // ── Overworld ─────────────────────────────────────────────────────────────
    private final Setting<Boolean> overworldBypass = sgOverworld.add(new BoolSetting.Builder()
        .name("overworld-bypass").defaultValue(true).build());

    private final Setting<Double> overworldMaxSpeed = sgOverworld.add(new DoubleSetting.Builder()
        .name("max-speed").defaultValue(0.286).min(0.1).sliderMax(1.0).build());

    private final Setting<Boolean> overworldGroundSpoof = sgOverworld.add(new BoolSetting.Builder()
        .name("ground-spoof").defaultValue(true).build());

    // ── Nether ────────────────────────────────────────────────────────────────
    private final Setting<Boolean> netherBypass = sgNether.add(new BoolSetting.Builder()
        .name("nether-bypass").defaultValue(true).build());

    private final Setting<Boolean> netherRoofBypass = sgNether.add(new BoolSetting.Builder()
        .name("roof-bypass").description("Cho phép đi trên bedrock roof y>127 mà không bị kick.")
        .defaultValue(true).build());

    private final Setting<Double> netherMaxSpeed = sgNether.add(new DoubleSetting.Builder()
        .name("max-speed").defaultValue(0.286).min(0.1).sliderMax(1.0).build());

    // ── End ───────────────────────────────────────────────────────────────────
    private final Setting<Boolean> endBypass = sgEnd.add(new BoolSetting.Builder()
        .name("end-bypass").defaultValue(true).build());

    private final Setting<Boolean> voidBypass = sgEnd.add(new BoolSetting.Builder()
        .name("void-bypass").description("Spoof Y khi rơi xuống void (y < 0) để không bị kick.")
        .defaultValue(true).build());

    private final Setting<Double> voidSpoofY = sgEnd.add(new DoubleSetting.Builder()
        .name("void-spoof-y").description("Y gửi về server khi đang ở void.").defaultValue(0.0).min(-64).sliderMax(10).build());

    private final Setting<Double> endMaxSpeed = sgEnd.add(new DoubleSetting.Builder()
        .name("max-speed").defaultValue(0.286).min(0.1).sliderMax(1.0).build());

    // ── State ─────────────────────────────────────────────────────────────────
    public static Dimension currentDim = Dimension.OVERWORLD;
    public static boolean   roofActive = false;
    public static boolean   voidActive = false;

    public enum Dimension { OVERWORLD, NETHER, END }

    public DimensionBypass() {
        super(KingMCCategory.CATEGORY, "dimension-bypass",
              "Bypass anti-cheat cho overworld / nether roof / end void.");
    }

    @Override
    public void onDeactivate() {
        currentDim = Dimension.OVERWORLD;
        roofActive = false;
        voidActive = false;
        DimensionBypass.groundSpoofActive = false;
        DimensionBypass.holdMovement      = false;
        DimensionBypass.overrideY         = false;
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;

        // ── Detect dimension ──────────────────────────────────────────────────
        var key = mc.world.getRegistryKey();
        if      (key == World.OVERWORLD) currentDim = Dimension.OVERWORLD;
        else if (key == World.NETHER)    currentDim = Dimension.NETHER;
        else if (key == World.END)       currentDim = Dimension.END;

        double y = mc.player.getY();

        // ── Reset ─────────────────────────────────────────────────────────────
        DimensionBypass.groundSpoofActive = false;
        DimensionBypass.holdMovement      = false;
        DimensionBypass.overrideY         = false;
        roofActive = false;
        voidActive = false;

        switch (currentDim) {
            case OVERWORLD -> {
                if (!overworldBypass.get()) return;
                if (overworldGroundSpoof.get()) DimensionBypass.groundSpoofActive = true;
                capSpeed(overworldMaxSpeed.get());
            }
            case NETHER -> {
                if (!netherBypass.get()) return;
                // Nether roof: y > 127 — server thường kick vì out of world
                if (netherRoofBypass.get() && y > 127) {
                    roofActive = true;
                    // Spoof Y về 127 để server nghĩ vẫn trong world
                    DimensionBypass.spoofedY  = 127.9;
                    DimensionBypass.overrideY = true;
                    DimensionBypass.groundSpoofActive = true;
                }
                capSpeed(netherMaxSpeed.get());
            }
            case END -> {
                if (!endBypass.get()) return;
                // Void: y < 0 — server kick vì fall into void
                if (voidBypass.get() && y < 0) {
                    voidActive = true;
                    DimensionBypass.spoofedY  = voidSpoofY.get();
                    DimensionBypass.overrideY = true;
                    DimensionBypass.groundSpoofActive = true;
                }
                capSpeed(endMaxSpeed.get());
            }
        }
    }

    private void capSpeed(double max) {
        if (mc.player == null) return;
        Vec3d vel = mc.player.getVelocity();
        double h = Math.sqrt(vel.x * vel.x + vel.z * vel.z);
        if (h > max) {
            double scale = max / h;
            mc.player.setVelocity(vel.x * scale, vel.y, vel.z * scale);
        }
    }

    // Static flags đọc bởi mixin
    public static boolean groundSpoofActive = false;
    public static boolean holdMovement      = false;
    public static boolean overrideY         = false;
    public static double  spoofedY          = 0;
          }
