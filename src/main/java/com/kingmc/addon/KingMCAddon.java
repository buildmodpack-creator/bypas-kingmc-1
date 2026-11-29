package com.kingmc.addon;

import com.kingmc.addon.category.KingMCCategory;
import com.kingmc.addon.modules.*;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import meteordevelopment.meteorclient.systems.modules.Modules;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class KingMCAddon extends MeteorAddon {

    public static final Logger LOG = LoggerFactory.getLogger("KingMC-Addon");

    @Override
    public void onRegisterCategories() {
        Modules.registerCategory(KingMCCategory.CATEGORY);
    }

    @Override
    public void onInitialize() {
        LOG.info("KingMC Addon initializing...");

        Modules.get().add(new RaidESP());
        Modules.get().add(new SusChunkFinder());
        Modules.get().add(new AntiCheatBypass());
        Modules.get().add(new AntiESPBypass());
        Modules.get().add(new AntiXRayBypass());
        Modules.get().add(new AntiFlyDetect());
        Modules.get().add(new AntiF3F4());
        Modules.get().add(new AntiDupeDetect());
        Modules.get().add(new AntiBan());
        Modules.get().add(new FreeCamBypass());
        Modules.get().add(new DeepESP());
        Modules.get().add(new DimensionBypass());
        Modules.get().add(new SpawnerESP());
        Modules.get().add(new SeedCracker());
        Modules.get().add(new PacketFix());

        LOG.info("KingMC Addon loaded — 15 modules registered.");
    }

    @Override
    public String getPackage() {
        return "com.kingmc.addon";
    }
}
