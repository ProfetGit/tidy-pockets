package io.github.profetgit.tidypockets.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** From 26.4 the inventory figures are drawn by EntityPortraitWidget; the hop moves the box the same way as before. */
//? if >=26.4 {
/*@Mixin(net.minecraft.client.gui.screens.social.EntityPortraitWidget.class)
public abstract class EntityPortraitMixin {
    @org.spongepowered.asm.mixin.Unique
    private static boolean tidypockets$inner;

    @org.spongepowered.asm.mixin.injection.Inject(method = "extractEntityInInventoryFollowsMouse(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIIIFFLnet/minecraft/world/entity/Entity;)V",
        at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true)
    private static void tidypockets$hopFigure(net.minecraft.client.gui.GuiGraphicsExtractor g, int x0, int y0, int x1, int y1, float size,
            float offsetY, net.minecraft.world.entity.Entity entity, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (tidypockets$inner || !(entity instanceof net.minecraft.world.entity.LivingEntity living)) return;
        float hop = io.github.profetgit.tidypockets.anim.PlayerHop.offset(living);
        if (hop == 0) return;
        tidypockets$inner = true;
        try {
            net.minecraft.client.gui.screens.social.EntityPortraitWidget.extractEntityInInventoryFollowsMouse(g, x0, Math.round(y0 - hop), x1,
                Math.round(y1 - hop), size, offsetY, entity);
        } finally {
            tidypockets$inner = false;
        }
        ci.cancel();
    }
}
*///?} else {
@Mixin(net.minecraft.client.Minecraft.class)
public abstract class EntityPortraitMixin {
}
//?}
