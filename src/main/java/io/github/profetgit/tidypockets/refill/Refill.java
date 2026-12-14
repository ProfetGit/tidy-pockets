package io.github.profetgit.tidypockets.refill;

import io.github.profetgit.tidypockets.anim.Anims;
import io.github.profetgit.tidypockets.config.Conflicts;
import io.github.profetgit.tidypockets.config.TidyConfig;
import io.github.profetgit.tidypockets.core.Rules;
import io.github.profetgit.tidypockets.inv.PlayerInv;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * Watches the main hand and offhand. When a stack runs out (placed, eaten, thrown, broken) or turns into its empty
 * container (bucket, bowl, bottle), swaps in the best matching stack from the inventory.
 */
public final class Refill {
    private static ItemStack lastMain = ItemStack.EMPTY, lastOff = ItemStack.EMPTY;
    private static int lastSelected = -1;
    private static boolean dropHeld;
    private static int ticks, lastAction = -1000, actions;
    private static final Swap[] swaps = new Swap[Inventory.SLOT_OFFHAND + 1];

    /** The last refill of a hand slot: where the stack came from, how big it was, and when. */
    private record Swap(Item item, int from, int count, int actions, int tick) {}

    private Refill() {}

    /** Called for every hand action (place, use, attack, mine); only stacks used up right after one are refilled. */
    public static void noteAction() {
        lastAction = ticks;
        actions++;
    }

    /** The random palette switched the selected slot just before a click: watch that slot for running out instead. */
    public static void retarget(int slot) {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return;
        lastSelected = slot;
        lastMain = p.getInventory().getItem(slot).copy();
    }

    public static void tick(Minecraft mc) {
        ticks++;
        LocalPlayer p = mc.player;
        if (p == null) {
            lastMain = lastOff = ItemStack.EMPTY;
            lastSelected = -1;
            return;
        }
        Inventory inv = p.getInventory();
        int sel = inv.getSelectedSlot();
        ItemStack main = inv.getItem(sel), off = inv.getItem(Inventory.SLOT_OFFHAND);
        boolean dropping = dropHeld || mc.options.keyDrop.isDown();
        dropHeld = mc.options.keyDrop.isDown();
        if (p.isUsingItem()) noteAction();
        if (mc.gui.screen() != null) java.util.Arrays.fill(swaps, null);
        boolean active = TidyConfig.get().refillEnabled && !Conflicts.sorting && mc.gui.screen() == null && !p.hasInfiniteMaterials()
            && !dropping && sel == lastSelected && ticks - lastAction <= 20;
        if (active) {
            if (ranOut(lastMain, main)) refill(p, lastMain, sel, sel);
            else if (TidyConfig.get().refillOffhand && ranOut(lastOff, off)) refill(p, lastOff, Inventory.SLOT_OFFHAND, PlayerInv.OFFHAND_BUTTON);
        }
        lastSelected = sel;
        lastMain = inv.getItem(sel).copy();
        lastOff = inv.getItem(Inventory.SLOT_OFFHAND).copy();
    }

    private static boolean ranOut(ItemStack before, ItemStack now) {
        if (before.isEmpty()) return false;
        if (now.isEmpty()) return true;
        return !now.is(before.getItem()) && before.getCount() == 1 && isEmptyContainer(now);
    }

    private static boolean isEmptyContainer(ItemStack s) {
        return s.is(Items.BUCKET) || s.is(Items.BOWL) || s.is(Items.GLASS_BOTTLE);
    }

    /**
     * With lag, a server count from before the last refill can arrive after it, so the new stack seems to run out early.
     * Swapping then would send it back. It is stale if the stack has not had enough uses to be gone and the slot it came
     * from is still empty (if the stack is back there, something else moved it and it has to be fetched again).
     */
    private static boolean stale(Inventory inv, ItemStack like, int slot) {
        Swap s = swaps[slot];
        return s != null && like.is(s.item) && ticks - s.tick < 40 && actions - s.actions < s.count && inv.getItem(s.from).isEmpty();
    }

    private static void refill(LocalPlayer p, ItemStack like, int slot, int button) {
        boolean tool = like.isDamageableItem();
        TidyConfig cfg = TidyConfig.get();
        int minRemaining = cfg.protect == TidyConfig.Protect.OFF ? 0 : cfg.protectMargin + 1;
        if (stale(p.getInventory(), like, slot)) return;
        int from = Rules.pick(PlayerInv.candidates(p, like, slot), tool, cfg.refillExactMatch && !tool, minRemaining);
        if (from < 0) return;
        if (io.github.profetgit.tidypockets.selftest.SelfTest.active()) {
            io.github.profetgit.tidypockets.TidyPockets.LOG.info("[refill] {} ran out in slot {}, swapping in slot {} ({}), last action {} ticks ago",
                like, slot, from, p.getInventory().getItem(from), ticks - lastAction);
        }
        PlayerInv.swapInto(p, from, button);
        swaps[slot] = new Swap(like.getItem(), from, p.getInventory().getItem(slot).getCount(), actions, ticks);
        Anims.refilled(slot);
    }
}
