package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;

public class FakeStats extends Module {

    private final SettingGroup sg = settings.getDefaultGroup();

    private final Setting<Integer> fakePing = sg.add(new IntSetting.Builder()
        .name("fake-ping").defaultValue(30).min(1).sliderMax(999).build());

    private final Setting<Integer> fakeFps = sg.add(new IntSetting.Builder()
        .name("fake-fps").defaultValue(144).min(10).sliderMax(999).build());

    public FakeStats() {
        super(KingMCCategory.CATEGORY, "fake-stats",
              "Hiện ping và FPS giả trên tab list.");
    }

    public int getFakePing() { return isActive() ? fakePing.get() : -1; }
    public int getFakeFps()  { return isActive() ? fakeFps.get()  : -1; }
}
