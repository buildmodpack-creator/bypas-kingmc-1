package com.kingmc.addon.modules.pvp;

import com.kingmc.addon.category.KingMCCategory;
import meteordevelopment.meteorclient.events.world.TickEvent;
import meteordevelopment.meteorclient.settings.*;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.EquipmentSlot;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.*;
import net.minecraft.registry.Registries;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class ElytraMaceSwap extends Module {

    private final SettingGroup sgGeneral = settings.getDefaultGroup();
    private final SettingGroup sgChain   = settings.createGroup("Chain Strike");

    private final Setting<Double> targetRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("target-range").defaultValue(20).min(5).sliderMax(60).build());

    private final Setting<Double> diveHeight = sgChain.add(new DoubleSetting.Builder()
        .name("dive-height").defaultValue(8).min(2).sliderMax(20).build());

    private final Setting<Double> swapY = sgChain.add(new DoubleSetting.Builder()
        .name("swap-to-chestplate-y").defaultValue(3).min(1).sliderMax(8).build());

    private final Setting<Boolean> axeShieldBreak = sgChain.add(new BoolSetting.Builder()
        .name("axe-shield-break").defaultValue(true).build());

    private final Setting<Boolean> pursueOnPearl = sgChain.add(new BoolSetting.Builder()
        .name("pursue-on-pearl").defaultValue(true).build());

    private final Setting<Boolean> fallAsElytra = sgChain.add(new BoolSetting.Builder()
        .name("fall-as-elytra").defaultValue(true).build());

    public enum State {
        IDLE, LOCKING, FLYING_TO, RISING, DIVING,
        SWAP_TO_PLATE, STRIKING, PURSUING, AXE_BREAKING, CHAIN_RISING
    }

    private State        state  = State.IDLE;
    private PlayerEntity target = null;
    private int maceSlot = -1;
    private int axeSlot  = -1;

    public ElytraMaceSwap() {
        super(KingMCCategory.CATEGORY, "elytra-mace-swap",
              "Auto elytra → khoá mục tiêu → bay tới → đổi mace → đập → chain.");
    }

    @Override
    public void onActivate()  { state = State.IDLE; target = null; }
    @Override
    public void onDeactivate(){ state = State.IDLE; target = null; }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        ClientPlayerEntity p = mc.player;
        findSlots();

        switch (state) {
            case IDLE -> {
                target = findTarget();
                if (target != null) state = State.LOCKING;
            }
            case LOCKING -> {
                if (dead()) { state = State.IDLE; return; }
                if (!hasElytra(p)) equipElytra();
                rotateToward(target.getPos());
                state = State.FLYING_TO;
            }
            case FLYING_TO -> {
                if (dead()) { state = State.IDLE; return; }
                double dist = p.distanceTo(target);
                if (pursueOnPearl.get() && dist > targetRange.get()) {
                    equipElytra(); firework();
                    rotateToward(target.getPos()); return;
                }
                if (dist < targetRange.get()) {
                    state = axeShieldBreak.get() && targetHasShield(target) && axeSlot != -1
                        ? State.AXE_BREAKING : State.RISING;
                }
                rotateToward(target.getPos()); firework();
            }
            case AXE_BREAKING -> {
                if (dead()) { state = State.IDLE; return; }
                if (axeSlot != -1) {
                    p.getInventory().selectedSlot = axeSlot;
                    mc.interactionManager.attackEntity(p, target);
                    p.swingHand(Hand.MAIN_HAND);
                }
                if (!targetHasShield(target)) state = State.RISING;
            }
            case RISING -> {
                if (dead()) { state = State.IDLE; return; }
                double targetY = target.getY() + diveHeight.get();
                if (p.getY() < targetY) {
                    equipElytra(); firework();
                    rotateToward(new Vec3d(target.getX(), targetY + 5, target.getZ()));
                } else { state = State.DIVING; }
            }
            case DIVING -> {
                if (dead()) { state = State.IDLE; return; }
                if (fallAsElytra.get()) rotateToward(target.getPos());
                if (p.getY() - target.getY() <= swapY.get()) state = State.SWAP_TO_PLATE;
            }
            case SWAP_TO_PLATE -> {
                equipChestplate();
                if (maceSlot != -1) p.getInventory().selectedSlot = maceSlot;
                state = State.STRIKING;
            }
            case STRIKING -> {
                if (dead()) { state = State.IDLE; return; }
                mc.interactionManager.attackEntity(p, target);
                p.swingHand(Hand.MAIN_HAND);
                state = State.CHAIN_RISING;
            }
            case CHAIN_RISING -> {
                if (dead()) { state = State.IDLE; return; }
                equipElytra();
                double targetY = target.getY() + diveHeight.get();
                if (p.getY() < targetY) {
                    firework();
                    rotateToward(new Vec3d(target.getX(), targetY + 5, target.getZ()));
                } else { state = State.DIVING; }
            }
            case PURSUING -> {
                if (dead()) { state = State.IDLE; return; }
                equipElytra(); firework();
                rotateToward(target.getPos());
                if (p.distanceTo(target) < targetRange.get()) state = State.RISING;
            }
        }
    }

    private boolean dead() { return target == null || !target.isAlive(); }

    private PlayerEntity findTarget() {
        PlayerEntity closest = null;
        double minDist = Double.MAX_VALUE;
        for (var e : mc.world.getPlayers()) {
            if (e == mc.player || !e.isAlive()) continue;
            double d = mc.player.distanceTo(e);
            if (d > targetRange.get() || d >= minDist) continue;
            minDist = d; closest = e;
        }
        return closest;
    }

    private void findSlots() {
        maceSlot = -1; axeSlot = -1;
        for (int i = 0; i < 9; i++) {
            var item = mc.player.getInventory().getStack(i).getItem();
            if (item instanceof MaceItem  && maceSlot == -1) maceSlot = i;
            if (item instanceof AxeItem   && axeSlot  == -1) axeSlot  = i;
        }
    }

    private boolean hasElytra(ClientPlayerEntity p) {
        // 1.21.4 — check bằng registry id
        var id = Registries.ITEM.getId(
            p.getEquippedStack(EquipmentSlot.CHEST).getItem()).toString();
        return id.equals("minecraft:elytra");
    }

    private void equipElytra() {
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            var id = Registries.ITEM.getId(
                mc.player.getInventory().getStack(i).getItem()).toString();
            if (id.equals("minecraft:elytra")) {
                swapToChest(i); return;
            }
        }
    }

    private void equipChestplate() {
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            var item = mc.player.getInventory().getStack(i).getItem();
            var id   = Registries.ITEM.getId(item).toString();
            if (id.equals("minecraft:elytra")) continue;
            if (item instanceof ArmorItem ai) {
                // 1.21.4 — dùng getType().getEquipmentSlot()
                var slot = ai.getType().getEquipmentSlot();
                if (slot == EquipmentSlot.CHEST) { swapToChest(i); return; }
            }
        }
    }

    private void swapToChest(int invSlot) {
        int screenSlot = invSlot < 9 ? invSlot + 36 : invSlot;
        mc.interactionManager.clickSlot(
            mc.player.currentScreenHandler.syncId,
            screenSlot, 0, SlotActionType.SWAP, mc.player);
    }

    private boolean targetHasShield(PlayerEntity p) {
        return p.getMainHandStack().getItem() instanceof ShieldItem
            || p.getOffHandStack().getItem() instanceof ShieldItem;
    }

    private void rotateToward(Vec3d pos) {
        var diff  = pos.subtract(mc.player.getEyePos());
        double len = diff.length();
        if (len == 0) return;
        mc.player.setYaw((float)Math.toDegrees(Math.atan2(-diff.x, diff.z)));
        mc.player.setPitch((float)Math.toDegrees(-Math.asin(diff.y / len)));
    }

    private void firework() {
        for (int i = 0; i < 9; i++) {
            if (mc.player.getInventory().getStack(i).getItem() == Items.FIREWORK_ROCKET) {
                int prev = mc.player.getInventory().selectedSlot;
                mc.player.getInventory().selectedSlot = i;
                mc.interactionManager.interactItem(mc.player, Hand.MAIN_HAND);
                mc.player.getInventory().selectedSlot = prev;
                return;
            }
        }
    }
}
