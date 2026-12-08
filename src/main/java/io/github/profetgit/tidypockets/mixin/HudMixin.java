package io.github.profetgit.tidypockets.mixin;

//? if >=1.21 {
import io.github.profetgit.tidypockets.anim.HudAnims;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.Hud;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Hud.class)
public abstract class HudMixin {
    // Another mod may skip the selector draw this pair surrounds (Axiom does, while its tool slot is selected), and then
    // only one of the two injections runs: pop only what was pushed.
    @org.spongepowered.asm.mixin.Unique private boolean tidypockets$gliding;

    @Inject(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite"))
    //? if <26.4 {
    private void tidypockets$glideSelector(GuiGraphicsExtractor g, DeltaTracker dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$glideSelector(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        g.pose().pushMatrix();
        g.pose().translate(HudAnims.selectorOffset(), 0);
        tidypockets$gliding = true;
    }

    @Inject(method = "extractItemHotbar", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/gui/GuiGraphicsExtractor;blitSprite"))
    //? if <26.4 {
    private void tidypockets$glideSelectorEnd(GuiGraphicsExtractor g, DeltaTracker dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$glideSelectorEnd(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        tidypockets$endGlide(g);
    }

    @Inject(method = "extractItemHotbar", at = @At("RETURN"))
    //? if <26.4 {
    private void tidypockets$glideSelectorReturn(GuiGraphicsExtractor g, DeltaTracker dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$glideSelectorReturn(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        tidypockets$endGlide(g);
    }

    @org.spongepowered.asm.mixin.Unique
    private void tidypockets$endGlide(GuiGraphicsExtractor g) {
        if (tidypockets$gliding) g.pose().popMatrix();
        tidypockets$gliding = false;
    }

    @Inject(method = "extractRenderState", at = @At("TAIL"))
    //? if <26.4 {
    private void tidypockets$showcaseOverlay(GuiGraphicsExtractor g, DeltaTracker dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$showcaseOverlay(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        if (io.github.profetgit.tidypockets.selftest.SelfTest.active() && io.github.profetgit.tidypockets.selftest.Director.active()) {
            io.github.profetgit.tidypockets.selftest.Director.overlay(g, false);
        }
    }

    @Inject(method = "extractSlot", at = @At("HEAD"))
    //? if <26.4 {
    private void tidypockets$slotHead(GuiGraphicsExtractor g, int x, int y, DeltaTracker dt, Player p, ItemStack stack, int seed, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$slotHead(GuiGraphicsExtractor g, int x, int y, Player p, ItemStack stack, int seed, CallbackInfo ci) {
    *///?}
        HudAnims.beforeSlot(g, x, y, p, stack, seed);
    }

    @Inject(method = "extractSlot", at = @At("RETURN"))
    //? if <26.4 {
    private void tidypockets$slotReturn(GuiGraphicsExtractor g, int x, int y, DeltaTracker dt, Player p, ItemStack stack, int seed, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$slotReturn(GuiGraphicsExtractor g, int x, int y, Player p, ItemStack stack, int seed, CallbackInfo ci) {
    *///?}
        HudAnims.afterSlot(g, x, y);
        io.github.profetgit.tidypockets.palette.Palette.drawHudPip(g, x, y, p, stack);
    }
}
//?} else {
/*import io.github.profetgit.tidypockets.anim.HudAnims;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class HudMixin {
    @org.spongepowered.asm.mixin.Unique private boolean tidypockets$gliding;

    @Inject(method = "renderHotbar", at = @At(value = "INVOKE", ordinal = 1,
        target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void tidypockets$glideSelector(float pt, GuiGraphics g, CallbackInfo ci) {
        g.pose().pushPose();
        g.pose().translate(HudAnims.selectorOffset(), 0);
        tidypockets$gliding = true;
    }

    @Inject(method = "renderHotbar", at = @At(value = "INVOKE", ordinal = 1, shift = At.Shift.AFTER,
        target = "Lnet/minecraft/client/gui/GuiGraphics;blit(Lnet/minecraft/resources/ResourceLocation;IIIIII)V"))
    private void tidypockets$glideSelectorEnd(float pt, GuiGraphics g, CallbackInfo ci) {
        tidypockets$endGlide(g);
    }

    @Inject(method = "renderHotbar", at = @At("RETURN"))
    private void tidypockets$glideSelectorReturn(float pt, GuiGraphics g, CallbackInfo ci) {
        tidypockets$endGlide(g);
    }

    @org.spongepowered.asm.mixin.Unique
    private void tidypockets$endGlide(GuiGraphics g) {
        if (tidypockets$gliding) g.pose().popPose();
        tidypockets$gliding = false;
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void tidypockets$showcaseOverlay(GuiGraphics g, float pt, CallbackInfo ci) {
        if (io.github.profetgit.tidypockets.selftest.SelfTest.active() && io.github.profetgit.tidypockets.selftest.Director.active()) {
            io.github.profetgit.tidypockets.selftest.Director.overlay(g, false);
        }
    }

    @Inject(method = "renderSlot", at = @At("HEAD"))
    private void tidypockets$slotHead(GuiGraphics g, int x, int y, float pt, Player p, ItemStack stack, int seed, CallbackInfo ci) {
        HudAnims.beforeSlot(g, x, y, p, stack, seed);
    }

    @Inject(method = "renderSlot", at = @At("RETURN"))
    private void tidypockets$slotReturn(GuiGraphics g, int x, int y, float pt, Player p, ItemStack stack, int seed, CallbackInfo ci) {
        HudAnims.afterSlot(g, x, y);
        io.github.profetgit.tidypockets.palette.Palette.drawHudPip(g, x, y, p, stack);
    }
}
*///?}
