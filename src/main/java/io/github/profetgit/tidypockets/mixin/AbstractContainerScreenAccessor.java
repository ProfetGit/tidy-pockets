package io.github.profetgit.tidypockets.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface AbstractContainerScreenAccessor {
    @Accessor("leftPos")
    int tidypockets$left();

    @Accessor("topPos")
    int tidypockets$top();

    @Accessor("imageWidth")
    int tidypockets$width();

    @Accessor("imageHeight")
    int tidypockets$height();

    //? if <26.4 {
    @Accessor("hoveredSlot")
    net.minecraft.world.inventory.Slot tidypockets$hoveredSlot();

    @org.spongepowered.asm.mixin.gen.Invoker("getHoveredSlot")
    net.minecraft.world.inventory.Slot tidypockets$hovered(double x, double y);
    //?} else {
    /*@org.spongepowered.asm.mixin.gen.Invoker("getHoveredSlot")
    net.minecraft.client.gui.components.inventory.SlotWidget tidypockets$hoveredWidget();
    *///?}
}
