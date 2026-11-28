package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;

public class RaidESP extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgColors  = settings.createGroup("Colors");

    private final Setting<Double> range = sgGeneral.add(new DoubleSetting.Builder()
        .name("range").defaultValue(128).min(16).sliderMax(256).build());

    private final Setting<Boolean> raidersOnly = sgGeneral.add(new BoolSetting.Builder()
        .name("raiders-only").defaultValue(false).build());

    private final Setting<ShapeMode> shapeMode = sgGeneral.add(new EnumSetting.Builder<ShapeMode>()
        .name("shape-mode").defaultValue(ShapeMode.Both).build());

    private final Setting<SettingColor> friendColor = sgColors.add(new ColorSetting.Builder()
        .name("friendly").defaultValue(new SettingColor(0, 255, 0, 150)).build());

    private final Setting<SettingColor> raiderColor = sgColors.add(new ColorSetting.Builder()
        .name("raider").defaultValue(new SettingColor(255, 50, 50, 180)).build());

    private final Setting<SettingColor> outlineColor = sgColors.add(new ColorSetting.Builder()
        .name("outline").defaultValue(new SettingColor(255, 255, 255, 255)).build());

    public RaidESP() {
        super(KingMCCategory.CATEGORY, "raid-esp",
              "Renders player boxes. Flags raiders by gear (sword/totem/bow/crystal).");
    }

    @EventHandler
    private void onRender(Render3DEvent event) {
        if (mc.world == null || mc.player == null) return;
        for (PlayerEntity player : mc.world.getPlayers()) {
            if (player == mc.player) continue;
            if (mc.player.distanceTo(player) > range.get()) continue;
            boolean raider = isRaider(player);
            if (raidersOnly.get() && !raider) continue;
            SettingColor fill = raider ? raiderColor.get() : friendColor.get();
            double x1 = player.getX() - 0.3, y1 = player.getY(), z1 = player.getZ() - 0.3;
            double x2 = player.getX() + 0.3, y2 = player.getY() + player.getHeight(), z2 = player.getZ() + 0.3;
            event.renderer.box(x1, y1, z1, x2, y2, z2, fill, outlineColor.get(), shapeMode.get(), 0);
        }
    }

    private boolean isRaider(PlayerEntity p) {
        Item main = p.getMainHandStack().getItem();
        Item off  = p.getOffHandStack().getItem();
        return main instanceof SwordItem || main instanceof BowItem
            || main instanceof CrossbowItem || main instanceof EndCrystalItem
            || isTotem(off) || isArmorHeavy(p);
    }

    private boolean isTotem(Item item) {
        return Registries.ITEM.getId(item).toString().equals("minecraft:totem_of_undying");
    }

    private boolean isArmorHeavy(PlayerEntity p) {
        int score = 0;
        for (ItemStack stack : p.getArmorItems()) {
            String id = Registries.ITEM.getId(stack.getItem()).toString();
            if (id.startsWith("minecraft:netherite_")) score += 2;
            else if (id.startsWith("minecraft:diamond_")) score++;
        }
        return score >= 4;
    }
}
