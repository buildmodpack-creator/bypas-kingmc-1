package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;

public class AntiF3F4 extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> blockHotkey = sgGeneral.add(new BoolSetting.Builder()
        .name("block-f3-f4-hotkey").description("Intercept F3+F4 so render distance does not change.")
        .defaultValue(true).build());

    private final Setting<Boolean> spoofViewDistance = sgGeneral.add(new BoolSetting.Builder()
        .name("spoof-view-distance").description("Spoof the view-distance value reported to the server.")
        .defaultValue(true).build());

    private final Setting<Integer> spoofedDistance = sgGeneral.add(new IntSetting.Builder()
        .name("spoofed-distance").defaultValue(10).min(2).sliderMax(32).build());

    public AntiF3F4() {
        super(KingMCCategory.CATEGORY, "anti-f3-f4",
              "Blocks F3+F4 render distance changes and spoofs view distance packets.");
    }

    public static boolean blockHotkeyActive() { return instance() != null && instance().blockHotkey.get() && instance().isActive(); }
    public static boolean spoofActive()       { return instance() != null && instance().spoofViewDistance.get() && instance().isActive(); }
    public static int     getSpoofedDistance(){ return instance() != null ? instance().spoofedDistance.get() : 10; }

    private static AntiF3F4 instance() {
        return meteordevelopment.meteorclient.systems.modules.Modules.get().get(AntiF3F4.class);
    }
}
