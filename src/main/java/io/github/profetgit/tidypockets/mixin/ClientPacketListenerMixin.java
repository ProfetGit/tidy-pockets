package io.github.profetgit.tidypockets.mixin;

import io.github.profetgit.tidypockets.selftest.SelfTest;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundContainerSetContentPacket;
import net.minecraft.network.protocol.game.ClientboundOpenScreenPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerMixin {
    @Inject(method = "handleOpenScreen", cancellable = true,
        at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/screens/MenuScreens;create(Lnet/minecraft/world/inventory/MenuType;Lnet/minecraft/client/Minecraft;ILnet/minecraft/network/chat/Component;)V"))
    private void tidypockets$quietOpen(ClientboundOpenScreenPacket packet, CallbackInfo ci) {
        if (io.github.profetgit.tidypockets.quickstack.QuickStackRunner.quietOpen(packet.getType(), packet.getContainerId())) ci.cancel();
    }

    @Inject(method = "handleContainerContent", at = @At("HEAD"))
    private void tidypockets$countResync(ClientboundContainerSetContentPacket packet, CallbackInfo ci) {
        if (SelfTest.active()) SelfTest.contentPackets++;
    }
}
