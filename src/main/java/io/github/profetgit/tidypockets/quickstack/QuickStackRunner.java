package io.github.profetgit.tidypockets.quickstack;

import io.github.profetgit.tidypockets.Compat;
import io.github.profetgit.tidypockets.TidyPockets;
import io.github.profetgit.tidypockets.config.TidyConfig;
import io.github.profetgit.tidypockets.core.QuickStack;
import io.github.profetgit.tidypockets.inv.ClickSender;
import io.github.profetgit.tidypockets.inv.Inv;
import io.github.profetgit.tidypockets.lock.SlotLocks;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ServerboundContainerClosePacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BarrelBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.ShulkerBoxBlock;
import net.minecraft.world.level.block.TrappedChestBlock;
import net.minecraft.world.level.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Quick stack: opens each storage block in reach through the normal block interaction, one at a time, nearest first,
 * moves the stacks it already holds into it and closes it again. The container screen is never built (see
 * {@link #quietOpen}); the player's view is never touched. Any interruption closes the open menu and stops the run.
 */
public final class QuickStackRunner {
    private enum State { IDLE, OPENING, DEPOSITING, GAP }

    private record Target(BlockPos pos, BlockHitResult hit) {}

    /** Vanilla's merge rule as an identity: same item and same components. */
    private record Same(ItemStack stack) {
        @Override
        public boolean equals(Object o) {
            return o instanceof Same s && ItemStack.isSameItemSameComponents(stack, s.stack);
        }

        @Override
        public int hashCode() {
            return Compat.stackHash(stack);
        }
    }

    private static final int OPEN_TIMEOUT = 30, DEPOSIT_TIMEOUT = 200;

    private static State state = State.IDLE;
    private static List<Target> queue = new ArrayList<>();
    private static int next, wait, settle;
    private static AbstractContainerMenu opened;
    private static List<Slot> picked = List.of();
    private static int[] before = new int[0];
    private static Vec3 origin = Vec3.ZERO;
    private static float health;
    private static boolean[] keysDown = new boolean[0];
    private static int items, containers;

    private QuickStackRunner() {}

    public static boolean active() {
        return state != State.IDLE;
    }

    private static KeyMapping[] moveKeys(Minecraft mc) {
        return new KeyMapping[] {mc.options.keyUp, mc.options.keyDown, mc.options.keyLeft, mc.options.keyRight,
            mc.options.keyJump, mc.options.keyShift};
    }

    /** Starts a run, or stops the one in progress. False when it could not start. */
    public static boolean start(Minecraft mc) {
        if (state != State.IDLE) {
            abort(mc);
            return true;
        }
        LocalPlayer p = mc.player;
        if (!TidyConfig.get().quickStack || p == null || mc.level == null || mc.gameMode == null || mc.getConnection() == null
            || p.isSpectator() || !p.isAlive() || p.containerMenu != p.inventoryMenu || !p.containerMenu.getCarried().isEmpty()) return false;
        if (p.isSecondaryUseActive() && (!p.getMainHandItem().isEmpty() || !p.getOffhandItem().isEmpty())) {
            Compat.overlay(p, Component.translatable("tidypockets.quickstack.sneak"));
            return false;
        }
        queue = collect(mc, p);
        if (queue.isEmpty()) return true;
        next = 0;
        items = containers = 0;
        origin = p.position();
        health = p.getHealth();
        KeyMapping[] keys = moveKeys(mc);
        keysDown = new boolean[keys.length];
        for (int i = 0; i < keys.length; i++) keysDown[i] = keys[i].isDown();
        wait = 1;
        state = State.GAP;
        return true;
    }

    public static void abort(Minecraft mc) {
        if (state == State.IDLE) return;
        LocalPlayer p = mc.player;
        if (p != null && state != State.DEPOSITING && p.containerMenu != p.inventoryMenu
            && mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> s && s.getMenu() == p.containerMenu) {
            p.closeContainer();
        }
        closeMenu(mc);
        finish(mc);
    }

    private static void finish(Minecraft mc) {
        state = State.IDLE;
        opened = null;
        picked = List.of();
        queue = new ArrayList<>();
    }

    private static void finishQuiet(Minecraft mc) {
        finish(mc);
    }

    // ---- which containers ----

    private static List<Target> collect(Minecraft mc, LocalPlayer p) {
        Level level = mc.level;
        Vec3 eye = p.getEyePosition();
        int r = (int) Math.ceil(Compat.blockRange(p)) + 1;
        BlockPos c = p.blockPosition();
        List<Target> targets = new ArrayList<>();
        List<QuickStack.Site> sites = new ArrayList<>();
        for (BlockPos mutable : BlockPos.betweenClosed(c.offset(-r, -r - 1, -r), c.offset(r, r + 1, r))) {
            BlockPos pos = mutable.immutable();
            BlockState st = level.getBlockState(pos);
            Block b = st.getBlock();
            boolean chest = b instanceof ChestBlock;
            if (!chest && !(b instanceof BarrelBlock) && !(b instanceof ShulkerBoxBlock)) continue;
            if (!Compat.inBlockRange(p, pos)) continue;
            long group = pos.asLong();
            if (chest) {
                if (ChestBlock.isChestBlockedAt(level, pos)) continue;
                if (st.getValue(ChestBlock.TYPE) != ChestType.SINGLE) {
                    BlockPos other = pos.relative(ChestBlock.getConnectedDirection(st));
                    if (ChestBlock.isChestBlockedAt(level, other)) continue;
                    group = Math.min(group, other.asLong());
                }
            } else if (b instanceof ShulkerBoxBlock && !shulkerOpens(level, pos, st)) {
                continue;
            }
            BlockHitResult hit = level.clip(new ClipContext(eye, Vec3.atCenterOf(pos), ClipContext.Block.OUTLINE, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.BLOCK || !hit.getBlockPos().equals(pos)) continue;
            targets.add(new Target(pos, hit));
            sites.add(new QuickStack.Site(group, new net.minecraft.world.phys.AABB(pos).distanceToSqr(eye), b instanceof TrappedChestBlock));
        }
        List<Target> out = new ArrayList<>();
        for (int i : QuickStack.order(sites, TidyConfig.get().quickStackTrapped)) out.add(targets.get(i));
        return out;
    }

    /** A shulker box whose lid has no room to open refuses the click, and the game then treats it like a plain block. */
    private static boolean shulkerOpens(Level level, BlockPos pos, BlockState st) {
        if (level.getBlockEntity(pos) instanceof ShulkerBoxBlockEntity be && be.getAnimationStatus() != ShulkerBoxBlockEntity.AnimationStatus.CLOSED) return true;
        Direction facing = st.getValue(ShulkerBoxBlock.FACING);
        return level.noCollision(Compat.shulkerLidBox(pos, facing).deflate(1.0E-6));
    }

    // ---- the open-screen packet ----

    /**
     * Called by the open-screen packet handler. While a run waits for its container, the menu is built and made the
     * player's current one exactly as vanilla does, but no screen is created or shown. True when it did that.
     */
    public static boolean quietOpen(MenuType<?> type, int containerId) {
        if (state != State.OPENING || opened != null) return false;
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null) return false;
        AbstractContainerMenu menu = type.create(containerId, p.getInventory());
        if (menu == null) return false;
        p.containerMenu = menu;
        opened = menu;
        settle = 0;
        return true;
    }

    // ---- the tick state machine ----

    public static void tick(Minecraft mc) {
        if (state == State.IDLE) return;
        try {
            step(mc);
        } catch (Throwable t) {
            TidyPockets.LOG.warn("Quick stack stopped: {}", t.toString());
            try {
                abort(mc);
            } finally {
                state = State.IDLE;
            }
        }
    }

    private static void step(Minecraft mc) {
        LocalPlayer p = mc.player;
        String why = interrupted(mc, p);
        if (why != null) {
            TidyPockets.LOG.debug("Quick stack stopped: {}", why);
            if (p == null) {
                state = State.IDLE;
                opened = null;
                queue = new ArrayList<>();
            } else {
                abort(mc);
            }
            return;
        }
        switch (state) {
            case GAP -> {
                if (--wait > 0) return;
                openNext(mc, p);
            }
            case OPENING -> {
                if (opened == null) {
                    if (++settle > OPEN_TIMEOUT) skip(mc);
                    return;
                }
                if (opened.getStateId() == 0 && ++settle < 4) return;
                deposit(mc, p);
            }
            case DEPOSITING -> {
                if (ClickSender.busy()) {
                    if (++settle > DEPOSIT_TIMEOUT) abort(mc);
                    return;
                }
                int left = 0;
                for (Slot s : picked) left += s.getItem().getCount();
                int total = 0;
                for (int n : before) total += n;
                int moved = total - left;
                if (moved > 0) {
                    items += moved;
                    containers++;
                }
                closeMenu(mc);
                gap(mc);
            }
            default -> {}
        }
    }

    private static void gap(Minecraft mc) {
        opened = null;
        picked = List.of();
        if (next >= queue.size()) {
            finishQuiet(mc);
            return;
        }
        wait = QuickStack.gapTicks(TidyConfig.get().safeMode);
        state = State.GAP;
        if (wait <= 0 && mc.player != null) openNext(mc, mc.player);
    }

    private static void skip(Minecraft mc) {
        closeMenu(mc);
        gap(mc);
    }

    private static void openNext(Minecraft mc, LocalPlayer p) {
        Target t = queue.get(next++);
        BlockState st = mc.level.getBlockState(t.pos);
        Block b = st.getBlock();
        if (!(b instanceof ChestBlock || b instanceof BarrelBlock || b instanceof ShulkerBoxBlock) || !Compat.inBlockRange(p, t.pos)) {
            gap(mc);
            return;
        }
        opened = null;
        settle = 0;
        state = State.OPENING;
        var result = mc.gameMode.useItemOn(p, InteractionHand.MAIN_HAND, t.hit);
        if (!result.consumesAction()) skip(mc);
    }

    private static void deposit(Minecraft mc, LocalPlayer p) {
        AbstractContainerMenu menu = opened;
        if (!Inv.isVanillaStorage(menu)) {
            skip(mc);
            return;
        }
        Set<Same> held = new HashSet<>();
        for (Slot c : Inv.containerSlots(menu, p)) if (c.hasItem()) held.add(new Same(c.getItem().copyWithCount(1)));
        List<Slot> mine = Inv.playerSlots(menu, p, TidyConfig.get().quickStackHotbar ? 0 : Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE);
        List<QuickStack.Own<Same>> own = new ArrayList<>();
        for (Slot s : mine) {
            own.add(s.hasItem() ? new QuickStack.Own<>(new Same(s.getItem().copyWithCount(1)), SlotLocks.isLocked(s.getContainerSlot())) : null);
        }
        List<Integer> take = QuickStack.pick(held, own);
        picked = new ArrayList<>();
        before = new int[take.size()];
        for (int i = 0; i < take.size(); i++) {
            Slot s = mine.get(take.get(i));
            picked.add(s);
            before[i] = s.getItem().getCount();
        }
        for (Slot s : picked) ClickSender.send(menu, s, 0, ContainerInput.QUICK_MOVE);
        settle = 0;
        state = State.DEPOSITING;
    }

    /** Why the run must stop now, or null. */
    private static String interrupted(Minecraft mc, LocalPlayer p) {
        if (p == null || mc.level == null || mc.gameMode == null || mc.getConnection() == null) return "no world";
        if (mc.gui.screen() != null) return "a screen opened";
        if (!p.isAlive()) return "dead";
        if (p.getHealth() < health) return "damage";
        health = Math.max(health, p.getHealth());
        Vec3 d = p.position().subtract(origin);
        if (QuickStack.movedTooFar(d.x, d.y, d.z)) return "moved";
        KeyMapping[] keys = moveKeys(mc);
        for (int i = 0; i < keys.length; i++) {
            boolean down = keys[i].isDown();
            if (down && !keysDown[i]) return "movement key";
            keysDown[i] = down;
        }
        if (state == State.OPENING && opened == null || state == State.GAP) {
            if (p.containerMenu != p.inventoryMenu) return "another menu opened";
        } else if (p.containerMenu != opened) {
            return "the menu changed";
        }
        return null;
    }

    /** Closes the open container without touching any screen: the packet vanilla sends, then the player's own menu again. */
    private static void closeMenu(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || p.containerMenu == p.inventoryMenu) return;
        if (mc.getConnection() != null) mc.getConnection().send(new ServerboundContainerClosePacket(p.containerMenu.containerId));
        p.containerMenu = p.inventoryMenu;
    }
}
