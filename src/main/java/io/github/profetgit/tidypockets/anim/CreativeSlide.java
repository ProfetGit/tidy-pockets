package io.github.profetgit.tidypockets.anim;

import io.github.profetgit.tidypockets.config.Conflicts;
import io.github.profetgit.tidypockets.config.TidyConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.inventory.Slot;

/**
 * The creative grid still scrolls row by row (that is what the menu holds), but each row change slides the items a few
 * pixels in from the scroll direction instead of jumping. Nothing is clipped, so no item is ever hidden mid-slide.
 */
public final class CreativeSlide {
    static final double SLIDE_MS = 90;
    static final double SLIDE_PX = 6;
    private static double start = -1e9;
    private static int direction;
    private static boolean active;

    private CreativeSlide() {}

    public static void rowChanged(int delta) {
        if (!TidyConfig.get().smoothScroll || Conflicts.scroll || !Ease.enabled() || delta == 0) return;
        start = Ease.now();
        direction = Integer.signum(delta);
    }

    /** True while the grid is sliding after a scroll: every picker slot changed its stack, which is no count change. */
    public static boolean sliding() {
        return Ease.progress(start, SLIDE_MS) < 1;
    }

    public static void before(AbstractContainerScreen<?> screen, GuiGraphicsExtractor g, Slot slot) {
        active = false;
        if (!(screen instanceof CreativeModeInventoryScreen) || Minecraft.getInstance().player == null
            || slot.container == Minecraft.getInstance().player.getInventory()) return;
        double t = Ease.progress(start, SLIDE_MS);
        if (t >= 1) return;
        float dy = (float) (direction * SLIDE_PX * (1 - Ease.outCubic(t)));
        g.pose().pushMatrix();
        g.pose().translate(0, dy);
        active = true;
    }

    public static void after(GuiGraphicsExtractor g) {
        if (!active) return;
        g.pose().popMatrix();
        active = false;
    }
}
