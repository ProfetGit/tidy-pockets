package io.github.profetgit.tidypockets.mixin;

import io.github.profetgit.tidypockets.anim.Anims;
import io.github.profetgit.tidypockets.anim.CreativeSlide;
import io.github.profetgit.tidypockets.anim.ScreenPop;
import io.github.profetgit.tidypockets.inv.Creative;
import io.github.profetgit.tidypockets.lock.LockGuard;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeModeInventoryScreenMixin {
    @Shadow
    private float scrollOffs;

    @Shadow
    private Slot destroyItemSlot;

    @Unique
    private float tidypockets$before;

    @Unique
    private boolean tidypockets$hadItem;

    //? if >=1.21.2 {
    private static final String EFFECTS =
        //? if <26.4 {
        "Lnet/minecraft/client/gui/screens/inventory/EffectsInInventory;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;II)V";
        //?} else {
        /*"Lnet/minecraft/client/gui/screens/inventory/EffectsInInventory;extractRenderState(Lnet/minecraft/client/gui/GuiGraphicsExtractor;)V";
        *///?}

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = EFFECTS))
    //? if <26.4 {
    private void tidypockets$popEffects(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$popEffects(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        ScreenPop.push((Screen) (Object) this, g);
    }

    @Inject(method = "extractRenderState", at = @At(value = "INVOKE", target = EFFECTS, shift = At.Shift.AFTER))
    //? if <26.4 {
    private void tidypockets$unpopEffects(GuiGraphicsExtractor g, int mx, int my, float dt, CallbackInfo ci) {
    //?} else {
    /*private void tidypockets$unpopEffects(GuiGraphicsExtractor g, CallbackInfo ci) {
    *///?}
        ScreenPop.pop(g);
    }
    //?}

    /** The creative screen handles clicks itself, without the {@code AbstractContainerScreen} version our guard hooks. */
    //? if <26.4 {
    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    private void tidypockets$clickHead(Slot slot, int id, int button, ContainerInput input, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("HEAD"), cancellable = true)
    private void tidypockets$clickHead(net.minecraft.client.gui.components.inventory.SlotWidget widget, int id, int button, ContainerInput input, CallbackInfo ci) {
        Slot slot = widget == null ? null : widget.slot();
    *///?}
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        if (LockGuard.blocks(self, slot, button, input)
            || (input == ContainerInput.QUICK_MOVE && slot != null && slot == destroyItemSlot && Creative.clearUnlocked(self))) {
            ci.cancel();
            return;
        }
        tidypockets$hadItem = slot != null && slot.hasItem();
        if (input == ContainerInput.QUICK_MOVE) Anims.beginMove(self.getMenu());
    }

    //? if <26.4 {
    @Inject(method = "slotClicked(Lnet/minecraft/world/inventory/Slot;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("RETURN"))
    private void tidypockets$clickReturn(Slot slot, int id, int button, ContainerInput input, CallbackInfo ci) {
    //?} else {
    /*@Inject(method = "slotClicked(Lnet/minecraft/client/gui/components/inventory/SlotWidget;IILnet/minecraft/world/inventory/ContainerInput;)V", at = @At("RETURN"))
    private void tidypockets$clickReturn(net.minecraft.client.gui.components.inventory.SlotWidget widget, int id, int button, ContainerInput input, CallbackInfo ci) {
        Slot slot = widget == null ? null : widget.slot();
    *///?}
        CreativeModeInventoryScreen self = (CreativeModeInventoryScreen) (Object) this;
        if (input == ContainerInput.QUICK_MOVE) Anims.endMove(self.getMenu());
        if (slot != null && Creative.tab(self) == Creative.Tab.ITEMS) Creative.poofIfDeleted(slot, tidypockets$hadItem, input);
    }

    @Inject(method = "mouseScrolled", at = @At("HEAD"))
    //? if >=1.20.2 {
    private void tidypockets$scrollHead(double x, double y, double sx, double sy, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*private void tidypockets$scrollHead(double x, double y, double sy, CallbackInfoReturnable<Boolean> cir) {
    *///?}
        tidypockets$before = scrollOffs;
    }

    @Inject(method = "mouseScrolled", at = @At("RETURN"))
    //? if >=1.20.2 {
    private void tidypockets$scrollReturn(double x, double y, double sx, double sy, CallbackInfoReturnable<Boolean> cir) {
    //?} else {
    /*private void tidypockets$scrollReturn(double x, double y, double sy, CallbackInfoReturnable<Boolean> cir) {
    *///?}
        if (scrollOffs != tidypockets$before) CreativeSlide.rowChanged(scrollOffs > tidypockets$before ? 1 : -1);
    }
}
