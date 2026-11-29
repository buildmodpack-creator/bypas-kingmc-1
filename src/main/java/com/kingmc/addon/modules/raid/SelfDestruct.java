package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;

public class SelfDestruct extends Module {

    private boolean triggered = false;

    public SelfDestruct() {
        super(KingMCCategory.CATEGORY, "self-destruct",
              "Tắt tất cả module ngay lập tức khi kích hoạt.");
    }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (!triggered) {
            triggered = true;
            for (Module m : Modules.get().getAll()) {
                if (m == this) continue;
                if (m.isActive()) m.toggle();
            }
            if (mc.player != null) {
                mc.player.sendMessage(
                    net.minecraft.text.Text.literal("[SelfDestruct] Đã tắt tất cả module."), true);
            }
            toggle(); // tự tắt
        }
    }

    @Override
    protected void onEnable() { triggered = false; }
}
