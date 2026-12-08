package io.github.profetgit.tidypockets.mixin;

import io.github.profetgit.tidypockets.anim.Blur;
import io.github.profetgit.tidypockets.anim.ScreenPop;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Screen.class)
public abstract class ScreenMixin {
    //? if >=1.21.6 {
    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
        //? if <26.4 {
        target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
        //?} else {
        /*target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
        *///?}
    //? if <26.4 {
    private void tidypockets$popBackground(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$popBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        ScreenPop.push((Screen) (Object) this, g);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        //? if <26.4 {
        target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
        //?} else {
        /*target = "Lnet/minecraft/client/gui/screens/Screen;extractBackground(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
        *///?}
    //? if <26.4 {
    private void tidypockets$unpopBackground(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$unpopBackground(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        ScreenPop.pop(g);
    }
    //?}

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE",
        //? if <26.4 {
        target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
        //?} else {
        /*target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
        *///?}
    //? if <26.4 {
    private void tidypockets$popContents(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$popContents(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        Screen self = (Screen) (Object) this;
        if (self instanceof AbstractContainerScreen<?>) ScreenPop.pushNone();
        else ScreenPop.push(self, g);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        //? if <26.4 {
        target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;IIF)V"))
        //?} else {
        /*target = "Lnet/minecraft/client/gui/screens/Screen;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V"))
        *///?}
    //? if <26.4 {
    private void tidypockets$unpopContents(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$unpopContents(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        ScreenPop.pop(g);
    }

    @Inject(method = "extractRenderStateWithTooltipAndSubtitles", at = @At("TAIL"))
    //? if <26.4 {
    private void tidypockets$showcaseOverlay(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$showcaseOverlay(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        if (io.github.profetgit.tidypockets.selftest.SelfTest.active() && io.github.profetgit.tidypockets.selftest.Director.active()) {
            g.nextStratum();
            io.github.profetgit.tidypockets.selftest.Director.overlay(g, true);
        }
    }

    //? if >=1.20.2 {
    @Inject(method = "extractBackground", at = @At("HEAD"))
    //? if <26.4 {
    private void tidypockets$backgroundHead(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$backgroundHead(GuiGraphicsExtractor g, CallbackInfo ci) {
        float dt = g.partialTicks();
    *///?}
        Screen self = (Screen) (Object) this;
        ScreenPop.pushIdentity(self, g);
        Blur.background(self, g, dt);
    }

    @Inject(method = "extractBackground", at = @At("RETURN"))
    //? if <26.4 {
    private void tidypockets$backgroundReturn(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$backgroundReturn(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        ScreenPop.pop(g);
    }
    //?} else {
    /*@Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"))
    private void tidypockets$backgroundHead(GuiGraphics g, CallbackInfo ci) {
        Screen self = (Screen) (Object) this;
        ScreenPop.pushIdentity(self, g);
        Blur.background(self, g, 0f);
    }

    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("RETURN"))
    private void tidypockets$backgroundReturn(GuiGraphics g, CallbackInfo ci) {
        ScreenPop.pop(g);
    }
    *///?}

    // before 1.21.6 container screens dim the world from inside the popped render, without going through renderBackground
    //? if >=1.20.2 && <1.21.6 {
    /*@Inject(method = "renderTransparentBackground", at = @At("HEAD"))
    private void tidypockets$dimHead(GuiGraphics g, CallbackInfo ci) {
        ScreenPop.pushIdentity((Screen) (Object) this, g);
    }

    @Inject(method = "renderTransparentBackground", at = @At("RETURN"))
    private void tidypockets$dimReturn(GuiGraphics g, CallbackInfo ci) {
        ScreenPop.pop(g);
    }
    *///?}
}
