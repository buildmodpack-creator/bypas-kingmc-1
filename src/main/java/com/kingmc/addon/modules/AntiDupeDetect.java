package com.kingmc.addon.modules;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.packets.PacketEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.network.packet.c2s.play.*;

public class AntiDupeDetect extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();

    private final Setting<Boolean> throttleClicks = sgGeneral.add(new BoolSetting.Builder()
        .name("throttle-slot-clicks").defaultValue(true).build());

    private final Setting<Integer> clickCooldownMs = sgGeneral.add(new IntSetting.Builder()
        .name("click-cooldown-ms").defaultValue(50).min(10).sliderMax(500).build());

    private final Setting<Boolean> throttleDrops = sgGeneral.add(new BoolSetting.Builder()
        .name("throttle-drops").defaultValue(true).build());

    private final Setting<Integer> dropCooldownMs = sgGeneral.add(new IntSetting.Builder()
        .name("drop-cooldown-ms").defaultValue(80).min(10).sliderMax(500).build());

    private final Setting<Boolean> stripBookNBT = sgGeneral.add(new BoolSetting.Builder()
        .name("strip-book-nbt").defaultValue(true).build());

    private long lastClickMs = 0;
    private long lastDropMs  = 0;

    public AntiDupeDetect() {
        super(KingMCCategory.CATEGORY, "anti-dupe-detect",
              "Masks dupe-related packet patterns. Throttles clicks/drops.");
    }

    @EventHandler
    private void onPacketSend(PacketEvent.Send event) {
        long now = System.currentTimeMillis();

        if (throttleClicks.get() && event.packet instanceof ClickSlotC2SPacket) {
            if (now - lastClickMs < clickCooldownMs.get()) { event.cancel(); return; }
            lastClickMs = now;
        }

        if (throttleDrops.get() && event.packet instanceof PlayerActionC2SPacket pkt) {
            if (pkt.getAction() == PlayerActionC2SPacket.Action.DROP_ITEM
             || pkt.getAction() == PlayerActionC2SPacket.Action.DROP_ALL_ITEMS) {
                if (now - lastDropMs < dropCooldownMs.get()) { event.cancel(); return; }
                lastDropMs = now;
            }
        }

        if (stripBookNBT.get() && event.packet instanceof BookUpdateC2SPacket) {
            AntiDupeDetect.stripNextBook = true;
        }
    }

    public static boolean stripNextBook = false;
}
