package com.kingmc.addon.modules.raid;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;

public class SelfDestruct extends Module {

    public SelfDestruct() {
        super(KingMCCategory.CATEGORY, "self-destruct",
              "Tắt tất cả module ngay lập tức khi kích hoạt.");
    }

    @Override
    protected void onEnable() {
        // Tắt tất cả module khác
        for (Module m : Modules.get().getAll()) {
            if (m == this) continue;
            if (m.isActive()) m.toggle();
        }
        // Tự tắt
        toggle();
        if (mc.player != null) {
            mc.player.sendMessage(
                net.minecraft.text.Text.literal("[SelfDestruct] Đã tắt tất cả module."), true);
        }
    }
}
