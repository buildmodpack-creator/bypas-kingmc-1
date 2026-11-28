package com.kingmc.addon.mixin;

import com.kingmc.addon.modules.*;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.network.packet.c2s.play.PlayerMoveC2SPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ClientPlayerEntity.class)
public abstract class MixinClientPlayerEntity {

    @ModifyVariable(method = "sendMovementPackets", at = @At("STORE"), ordinal = 0)
    private boolean modifyOnGround(boolean original) {
        if (AntiCheatBypass.groundSpoofActive)  return true;
        if (AntiFlyDetect.forceLandFrame)        return true;
        if (DimensionBypass.groundSpoofActive)   return true;
        return original;
    }

    @Redirect(
        method = "sendMovementPackets",
        at = @At(value = "INVOKE",
                 target = "Lnet/minecraft/client/network/ClientPlayNetworkHandler;sendPacket(Lnet/minecraft/network/packet/Packet;)V",
                 ordinal = 0)
    )
    private void interceptPositionPacket(
        net.minecraft.client.network.ClientPlayNetworkHandler handler,
        net.minecraft.network.packet.Packet<?> packet
    ) {
        if (AntiCheatBypass.holdPacket) return;
        if (DimensionBypass.holdMovement) return;

        boolean onGround = AntiCheatBypass.groundSpoofActive
                        || AntiFlyDetect.forceLandFrame
                        || DimensionBypass.groundSpoofActive;

        // Resolve Y — priority: FreeCam > DimensionBypass > AntiFly
        boolean useCustomY = FreeCamBypass.overridePos
                          || DimensionBypass.overrideY
                          || AntiFlyDetect.useSpoofedY;

        if (packet instanceof PlayerMoveC2SPacket.PositionAndOnGround p) {
            double x = FreeCamBypass.overridePos ? FreeCamBypass.spoofX : p.getX(0);
            double y = FreeCamBypass.overridePos   ? FreeCamBypass.spoofY
                     : DimensionBypass.overrideY   ? DimensionBypass.spoofedY
                     : AntiFlyDetect.useSpoofedY   ? AntiFlyDetect.spoofedY
                     : p.getY(0);
            double z = FreeCamBypass.overridePos ? FreeCamBypass.spoofZ : p.getZ(0);
            handler.sendPacket(new PlayerMoveC2SPacket.PositionAndOnGround(
                x, y, z, onGround || p.isOnGround(), p.horizontalCollision()));
            return;
        }

        if (packet instanceof PlayerMoveC2SPacket.Full p) {
            float yaw   = FreeCamBypass.overrideRot      ? FreeCamBypass.spoofYaw
                        : AntiESPBypass.overrideRotation  ? AntiESPBypass.clampedYaw   : p.getYaw(0);
            float pitch = FreeCamBypass.overrideRot      ? FreeCamBypass.spoofPitch
                        : AntiESPBypass.overrideRotation  ? AntiESPBypass.clampedPitch  : p.getPitch(0);
            double x = FreeCamBypass.overridePos ? FreeCamBypass.spoofX : p.getX(0);
            double y = FreeCamBypass.overridePos   ? FreeCamBypass.spoofY
                     : DimensionBypass.overrideY   ? DimensionBypass.spoofedY
                     : AntiFlyDetect.useSpoofedY   ? AntiFlyDetect.spoofedY
                     : p.getY(0);
            double z = FreeCamBypass.overridePos ? FreeCamBypass.spoofZ : p.getZ(0);
            handler.sendPacket(new PlayerMoveC2SPacket.Full(
                x, y, z, yaw, pitch, onGround || p.isOnGround(), p.horizontalCollision()));
            return;
        }

        handler.sendPacket(packet);
    }
}
