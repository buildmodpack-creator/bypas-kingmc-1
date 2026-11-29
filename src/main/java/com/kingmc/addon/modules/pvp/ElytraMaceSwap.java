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
import net.minecraft.util.Hand;
import net.minecraft.util.math.Vec3d;

public class ElytraMaceSwap extends Module {

    private final SettingGroup sgGeneral  = settings.getDefaultGroup();
    private final SettingGroup sgChain    = settings.createGroup("Chain Strike");

    private final Setting<Double> targetRange = sgGeneral.add(new DoubleSetting.Builder()
        .name("target-range").defaultValue(20).min(5).sliderMax(60).build());

    private final Setting<Double> diveHeight = sgChain.add(new DoubleSetting.Builder()
        .name("dive-height").description("Bay lên bao nhiêu block trước khi đập.")
        .defaultValue(8).min(2).sliderMax(20).build());

    private final Setting<Double> swapY = sgChain.add(new DoubleSetting.Builder()
        .name("swap-to-chestplate-y").description("Đổi sang áo khi còn cách mục tiêu bao nhiêu block Y.")
        .defaultValue(3).min(1).sliderMax(8).build());

    private final Setting<Boolean> axeShieldBreak = sgChain.add(new BoolSetting.Builder()
        .name("axe-shield-break").description("Dùng rìu phá khiên trước khi mace nếu địch dùng khiên.")
        .defaultValue(true).build());

    private final Setting<Boolean> pursueOnPearl = sgChain.add(new BoolSetting.Builder()
        .name("pursue-on-pearl").description("Tự đổi elytra đuổi theo khi địch dùng pearl chạy.")
        .defaultValue(true).build());

    private final Setting<Boolean> fallAsElytra = sgChain.add(new BoolSetting.Builder()
        .name("fall-as-elytra").description("Rơi dạng elytra, chỉ đổi áo khi gần tới.")
        .defaultValue(true).build());

    public enum State {
        IDLE, LOCKING, FLYING_TO, RISING, DIVING, SWAP_TO_PLATE, STRIKING,
        PURSUING, AXE_BREAKING, CHAIN_RISING
    }

    private State      state       = State.IDLE;
    private PlayerEntity target    = null;
    private int        maceSlot    = -1;
    private int        axeSlot     = -1;
    private int        chestSlot   = -1; // inventory slot của chestplate thường
    private long       lastStateMs = 0;

    public ElytraMaceSwap() {
        super(KingMCCategory.CATEGORY, "elytra-mace-swap",
              "Auto elytra → khoá mục tiêu → bay tới → đổi mace → đập → chain liên tục.");
    }

    @Override
    protected void onEnable()  { state = State.IDLE; target = null; }
    @Override
    protected void onDisable() { state = State.IDLE; target = null; }

    @EventHandler
    private void onTick(TickEvent.Pre event) {
        if (mc.player == null || mc.world == null) return;
        ClientPlayerEntity p = mc.player;

        findInventorySlots();

        switch (state) {
            case IDLE -> {
                target = findTarget();
                if (target != null) state = State.LOCKING;
            }

            case LOCKING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                // Equip elytra nếu chưa có
                if (!hasElytra(p)) equipElytra();
                // Rotate về phía mục tiêu
                rotateToward(target.getPos());
                state = State.FLYING_TO;
            }

            case FLYING_TO -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                double dist = p.distanceTo(target);

                // Nếu địch dùng pearl chạy xa
                if (pursueOnPearl.get() && dist > targetRange.get()) {
                    equipElytra();
                    firework();
                    rotateToward(target.getPos());
                    return;
                }

                if (dist < targetRange.get()) {
                    // Check khiên
                    if (axeShieldBreak.get() && targetHasShield(target) && axeSlot != -1) {
                        state = State.AXE_BREAKING;
                    } else {
                        state = State.RISING;
                    }
                }
                rotateToward(target.getPos());
                firework();
            }

            case AXE_BREAKING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                // Equip elytra, bay tới, đổi rìu, đánh phá khiên
                if (axeSlot != -1) {
                    p.getInventory().selectedSlot = axeSlot;
                    mc.interactionManager.attackEntity(p, target);
                    p.swingHand(Hand.MAIN_HAND);
                }
                // Chuyển sang bay lên để đập mace
                if (!targetHasShield(target)) state = State.RISING;
            }

            case RISING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                // Bay lên đủ độ cao
                double targetY = target.getY() + diveHeight.get();
                if (p.getY() < targetY) {
                    // Giữ elytra, bay lên
                    equipElytra();
                    firework();
                    rotateToward(new Vec3d(target.getX(), targetY + 5, target.getZ()));
                } else {
                    state = State.DIVING;
                }
            }

            case DIVING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                double dy = p.getY() - target.getY();

                if (fallAsElytra.get()) {
                    // Rơi dạng elytra
                    rotateToward(target.getPos());
                }

                // Gần tới đổi áo
                if (dy <= swapY.get()) {
                    state = State.SWAP_TO_PLATE;
                }
            }

            case SWAP_TO_PLATE -> {
                // Đổi sang chestplate thường
                equipChestplate();
                // Cầm mace
                if (maceSlot != -1) p.getInventory().selectedSlot = maceSlot;
                state = State.STRIKING;
            }

            case STRIKING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                // Đập không delay
                mc.interactionManager.attackEntity(p, target);
                p.swingHand(Hand.MAIN_HAND);

                // Chain: ngay sau đó đổi elytra lên lại
                state = State.CHAIN_RISING;
            }

            case CHAIN_RISING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                // Đổi elytra ngay
                equipElytra();
                // Bay lên lại
                double targetY = target.getY() + diveHeight.get();
                if (p.getY() < targetY) {
                    firework();
                    rotateToward(new Vec3d(target.getX(), targetY + 5, target.getZ()));
                } else {
                    state = State.DIVING; // Loop lại
                }
            }

            case PURSUING -> {
                if (target == null || !target.isAlive()) { state = State.IDLE; return; }
                equipElytra();
                firework();
                rotateToward(target.getPos());
                if (p.distanceTo(target) < targetRange.get()) state = State.RISING;
            }
        }
    }

    private PlayerEntity findTarget() {
        PlayerEntity closest = null;
        double minDist = Double.MAX_VALUE;
        for (var e : mc.world.getPlayers()) {
            if (e == mc.player) continue;
            if (!e.isAlive()) continue;
            double d = mc.player.distanceTo(e);
            if (d > targetRange.get()) continue;
            if (d < minDist) { minDist = d; closest = e; }
        }
        return closest;
    }

    private void findInventorySlots() {
        maceSlot = -1; axeSlot = -1;
        for (int i = 0; i < 9; i++) {
            var item = mc.player.getInventory().getStack(i).getItem();
            if (item instanceof MaceItem && maceSlot == -1) maceSlot = i;
            if (item instanceof AxeItem && axeSlot == -1)   axeSlot  = i;
        }
    }

    private boolean hasElytra(ClientPlayerEntity p) {
        return p.getEquippedStack(EquipmentSlot.CHEST).getItem() instanceof ElytraItem;
    }

    private void equipElytra() {
        // Tìm elytra trong inventory và equip vào chest slot
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            if (mc.player.getInventory().getStack(i).getItem() instanceof ElytraItem) {
                // Swap với chest slot
                mc.interactionManager.clickSlot(
                    mc.player.currentScreenHandler.syncId,
                    inventoryToScreen(i), 0,
                    net.minecraft.screen.slot.SlotActionType.SWAP,
                    mc.player);
                return;
            }
        }
    }

    private void equipChestplate() {
        for (int i = 0; i < mc.player.getInventory().size(); i++) {
            var item = mc.player.getInventory().getStack(i).getItem();
            if (item instanceof ArmorItem ai && ai.getSlotType() == EquipmentSlot.CHEST
                && !(item instanceof ElytraItem)) {
                mc.interactionManager.clickSlot(
                    mc.player.currentScreenHandler.syncId,
                    inventoryToScreen(i), 0,
                    net.minecraft.screen.slot.SlotActionType.SWAP,
                    mc.player);
                return;
            }
        }
    }

    private int inventoryToScreen(int invSlot) {
        // Inventory slots 9-35 → screen 9-35, hotbar 0-8 → screen 36-44
        if (invSlot < 9) return invSlot + 36;
        return invSlot;
    }

    private boolean targetHasShield(PlayerEntity p) {
        return p.getMainHandStack().getItem() instanceof ShieldItem
            || p.getOffHandStack().getItem() instanceof ShieldItem;
    }

    private void rotateToward(Vec3d pos) {
        var diff  = pos.subtract(mc.player.getEyePos());
        double yaw   = Math.toDegrees(Math.atan2(-diff.x, diff.z));
        double pitch = Math.toDegrees(-Math.asin(diff.y / diff.length()));
        mc.player.setYaw((float)yaw);
        mc.player.setPitch((float)pitch);
    }

    private void firework() {
        // Dùng firework trong hotbar để boost elytra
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
