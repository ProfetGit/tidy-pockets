package io.github.profetgit.tidypockets.mixin;

import org.spongepowered.asm.mixin.Mixin;

/** From 26.4 a container's slots are SlotWidgets drawn in screen coordinates; before that the screen drew them itself (AbstractContainerScreenMixin). */
//? if >=26.4 {
/*@Mixin(net.minecraft.client.gui.components.inventory.SlotWidget.class)
public abstract class SlotWidgetMixin {
    @org.spongepowered.asm.mixin.Unique
    private static net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> tidypockets$screen() {
        return net.minecraft.client.Minecraft.getInstance().gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c ? c : null;
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true)
    private void tidypockets$slotHead(net.minecraft.client.gui.GuiGraphicsExtractor g, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var self = (net.minecraft.client.gui.components.inventory.SlotWidget) (Object) this;
        var slot = self.slot();
        var screen = tidypockets$screen();
        if (screen == null || !slot.isActive()) return;
        int ox = self.getX() + 1 - slot.x, oy = self.getY() + 1 - slot.y;
        io.github.profetgit.tidypockets.anim.CreativeSlide.before(screen, g, slot);
        if (!io.github.profetgit.tidypockets.anim.SlotAnims.before(g, slot, ox, oy)) {
            io.github.profetgit.tidypockets.anim.CreativeSlide.after(g);
            g.pose().pushMatrix();
            g.pose().translate(ox, oy);
            io.github.profetgit.tidypockets.anim.SlotAnims.puff(g, slot);
            if (io.github.profetgit.tidypockets.anim.SlotAnims.showsUnderFlight(slot)) io.github.profetgit.tidypockets.screen.SlotOverlay.afterSlot(screen, g, slot);
            g.pose().popMatrix();
            ci.cancel();
        }
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "extractWidgetRenderState", at = @org.spongepowered.asm.mixin.injection.At("RETURN"))
    private void tidypockets$slotTail(net.minecraft.client.gui.GuiGraphicsExtractor g, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        var self = (net.minecraft.client.gui.components.inventory.SlotWidget) (Object) this;
        var slot = self.slot();
        var screen = tidypockets$screen();
        if (screen == null || !slot.isActive()) return;
        int ox = self.getX() + 1 - slot.x, oy = self.getY() + 1 - slot.y;
        io.github.profetgit.tidypockets.anim.SlotAnims.after(g, slot);
        io.github.profetgit.tidypockets.anim.CreativeSlide.after(g);
        g.pose().pushMatrix();
        g.pose().translate(ox, oy);
        io.github.profetgit.tidypockets.anim.SlotAnims.puff(g, slot);
        io.github.profetgit.tidypockets.screen.SlotOverlay.afterSlot(screen, g, slot);
        g.pose().popMatrix();
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "extractTooltipForNextRenderPass", at = @org.spongepowered.asm.mixin.injection.At("HEAD"), cancellable = true)
    private void tidypockets$quietShowcase(net.minecraft.client.gui.GuiGraphicsExtractor g, org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
        if (io.github.profetgit.tidypockets.selftest.SelfTest.active() && io.github.profetgit.tidypockets.selftest.Director.active()) ci.cancel();
    }

    @org.spongepowered.asm.mixin.injection.Inject(method = "mouseScrolled", at = @org.spongepowered.asm.mixin.injection.At("RETURN"), cancellable = true)
    private void tidypockets$mouseScrolled(double x, double y, double scrollX, double scrollY, org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        var screen = tidypockets$screen();
        if (screen == null) return;
        var self = (net.minecraft.client.gui.components.inventory.SlotWidget) (Object) this;
        if (io.github.profetgit.tidypockets.mouse.MouseTweaks.scrolled(screen, self.slot(), scrollY, io.github.profetgit.tidypockets.Compat.shiftDown())) cir.setReturnValue(true);
    }
}
*///?} else {
@Mixin(net.minecraft.client.Minecraft.class)
public abstract class SlotWidgetMixin {
}
//?}
