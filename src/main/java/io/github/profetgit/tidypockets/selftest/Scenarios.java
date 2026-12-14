package io.github.profetgit.tidypockets.selftest;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.profetgit.tidypockets.core.ClickPlanner;
import io.github.profetgit.tidypockets.core.Stack;
import io.github.profetgit.tidypockets.inv.Creative;
import io.github.profetgit.tidypockets.inv.Inv;
import io.github.profetgit.tidypockets.inv.StackKeys;
import io.github.profetgit.tidypockets.lock.SlotLocks;
import io.github.profetgit.tidypockets.palette.Palette;
import io.github.profetgit.tidypockets.mixin.AbstractContainerScreenAccessor;
import io.github.profetgit.tidypockets.mixin.CreativeScreenInvoker;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.ContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.client.gui.screens.inventory.EnchantmentScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.inventory.SmithingScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import io.github.profetgit.tidypockets.config.TidyConfig;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

final class Scenarios {
    private static final int LEFT = InputConstants.MOUSE_BUTTON_LEFT;
    private static final int MIDDLE = InputConstants.MOUSE_BUTTON_MIDDLE;

    private static Stack[] expected;
    private static Map<String, Integer> totalsBefore;
    private static List<ItemStack> serverView;
    private static List<ItemStack> lockedBefore;

    private Scenarios() {}

    static Script build() {
        Script s = new Script();
        createWorld(s);
        sortChest(s, "sort-chest", 11, false, 0.7);
        sortChest(s, "sort-double-chest", 12, true, 0.8);
        sortChest(s, "sort-full-chest-bundles", 13, false, 1.0);
        sortPlayer(s);
        if (io.github.profetgit.tidypockets.TidyPockets.platform().isModLoaded("controlify")) sortChest(s, "controlify-sort-chest", 14, false, 0.8, true);
        refill(s);
        protect(s);
        mergeFlight(s);
        stowShake(s);
        palette(s);
        mouse(s);
        tools(s);
        locks(s);
        anims(s);
        pictures(s);
        creative(s);
        return s;
    }

    private static int[] qsServer = new int[8];
    private static boolean qsSawScreen, qsStarted, qsServerMenuOpen;

    private static int countIn(Container c, net.minecraft.world.item.Item item) {
        int n = 0;
        for (int i = 0; i < c.getContainerSize(); i++) if (c.getItem(i).is(item)) n += c.getItem(i).getCount();
        return n;
    }

    private static Container containerAt(ServerLevel level, BlockPos at) {
        BlockState st = level.getBlockState(at);
        if (st.getBlock() instanceof ChestBlock cb) return ChestBlock.getContainer(cb, st, level, at, true);
        return (Container) level.getBlockEntity(at);
    }

    /** Refill against a dedicated server: the harness sets blocks and items by console, this plays with real held keys. */
    static Script buildRefillRemote() {
        Script s = new Script();
        refillStage(s, "bridge", 3, 40);
        List<Integer> gaps = new ArrayList<>();
        int[] placed = {0}, last = {0}, tick = {0};
        s.run(mc -> {
                mc.player.setYRot(0);
                mc.player.setXRot(80);
                mc.options.keyShift.setDown(true);
            })
            .waitTicks(10)
            .run(mc -> {
                mc.options.keyDown.setDown(true);
                mc.options.keyUse.setDown(true);
            })
            .capture("refill-mp-bridge", 1);
        s.steps.add(mc -> {
            tick[0]++;
            int n = 0;
            while (mc.level.getBlockState(new BlockPos(0, -57, -1 - n)).is(Blocks.STONE)) n++;
            if (n > placed[0]) {
                if (placed[0] > 0) gaps.add(tick[0] - last[0]);
                last[0] = tick[0];
                placed[0] = n;
            }
            return n >= 14 || tick[0] >= 400;
        });
        s.run(mc -> {
                mc.options.keyUse.setDown(false);
                mc.options.keyDown.setDown(false);
            })
            .run(mc -> io.github.profetgit.tidypockets.TidyPockets.LOG.info("RF_GAPS bridge placed={} gaps={}", placed[0], gaps));
        refillEnd(s, "bridge");

        refillStage(s, "row", 1, 10);
        List<Integer> rowGaps = new ArrayList<>();
        int[] done = {0}, rowLast = {0}, rowTick = {0};
        s.run(mc -> mc.options.keyShift.setDown(true)).waitTicks(5)
            .run(mc -> {
                aimAtCell(mc, 0);
            })
            .waitTicks(3)
            .run(mc -> mc.options.keyUse.setDown(true));
        s.steps.add(mc -> {
            rowTick[0]++;
            while (done[0] < 15 && mc.level.getBlockState(rowCell(done[0]).above()).is(Blocks.STONE)) {
                if (done[0] > 0) rowGaps.add(rowTick[0] - rowLast[0]);
                rowLast[0] = rowTick[0];
                done[0]++;
            }
            if (done[0] < 15) aimAtCell(mc, done[0]);
            return done[0] >= 15 || rowTick[0] >= 300;
        });
        s.run(mc -> mc.options.keyUse.setDown(false))
            .run(mc -> io.github.profetgit.tidypockets.TidyPockets.LOG.info("RF_GAPS row placed={} gaps={}", done[0], rowGaps));
        s.check("refill-mp row: held use placed all 15, none dropped", mc -> done[0] == 15 && rowGaps.stream().allMatch(g -> g == 4)
            ? null : "placed " + done[0] + " gaps " + rowGaps);
        refillEnd(s, "row");

        refillStage(s, "chest", 1, 40);
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(new BlockPos(0, -60, 2))));
        refillEnd(s, "chest");

        refillStage(s, "spam", 2, 40);
        for (int i = 0; i < 4; i++) {
            int cell = i;
            s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(rowCell(cell)))).waitTicks(2);
        }
        s.waitTicks(40)
            .check("refill-mp spam: the refilled stack stays in the hotbar, spares untouched", mc -> {
                Inventory inv = mc.player.getInventory();
                return inv.getItem(0).getCount() >= 36 && inv.getItem(9).getCount() == 2 && inv.getItem(10).getCount() == 2
                    && inv.getItem(11).isEmpty() ? null : dump(mc);
            })
            .run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)))
            .waitTicks(10)
            .capture("refill-mp-spam-inventory", 1)
            .waitTicks(5)
            .run(mc -> mc.gui.setScreen(null));
        refillEnd(s, "spam");

        s.run(Scenarios::writeRefillPack);
        refillStage(s, "third", 1, 40);
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(new BlockPos(0, -61, 2))))
            .waitTicks(40)
            .check("refill-mp third: a server-side refill of the same stack still ends in the hotbar", mc -> {
                String a = inv(mc, 0, Items.STONE, 40);
                return a != null ? a : inv(mc, 11, null, 0);
            });
        refillEnd(s, "third");

        refillStage(s, "protected", 1, 40);
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(new BlockPos(0, -61, 2))));
        refillEnd(s, "protected");
        s.run(mc -> mc.options.keyShift.setDown(false));
        return s;
    }

    private static BlockPos rowCell(int i) {
        return new BlockPos(new int[] {-2, 2, -1, 1, 0}[i % 5], -61, 3 - i / 5);
    }

    private static void aimAtCell(Minecraft mc, int i) {
        Vec3 d = Vec3.atCenterOf(rowCell(i)).add(0, 0.5, 0).subtract(mc.player.getEyePosition());
        mc.player.setYRot((float) Math.toDegrees(Math.atan2(-d.x, d.z)));
        mc.player.setXRot((float) -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z))));
    }

    private static void refillStage(Script s, String name, int first, int spare) {
        s.run(mc -> io.github.profetgit.tidypockets.TidyPockets.LOG.info("RF_STAGE {}", name))
            .until(name + " items from the server", 600, mc -> mc.player.getInventory().getItem(0).getCount() == first
                && mc.player.getInventory().getItem(11).getCount() == spare
                && mc.level.getBlockState(new BlockPos(5, -60, 5)).is(marker(name)))
            .run(mc -> mc.player.getInventory().setSelectedSlot(0))
            .waitTicks(20);
    }

    private static Block marker(String name) {
        return switch (name) {
            case "bridge" -> Blocks.OAK_PLANKS;
            case "row" -> Blocks.SPRUCE_PLANKS;
            case "chest" -> Blocks.BIRCH_PLANKS;
            case "spam" -> Blocks.JUNGLE_PLANKS;
            case "third" -> Blocks.CHERRY_PLANKS;
            default -> Blocks.ACACIA_PLANKS;
        };
    }

    private static void refillEnd(Script s, String name) {
        s.waitTicks(60)
            .run(mc -> io.github.profetgit.tidypockets.TidyPockets.LOG.info("RF_END {} {}", name, dump(mc)))
            .capture("refill-mp-" + name, 1)
            .waitTicks(40);
    }

    /** Something else on the server refills the hand first: a datapack that moves the same stack in as the block is placed. */
    private static void writeRefillPack(Minecraft mc) {
        try {
            java.nio.file.Path pack = mc.gameDirectory.toPath().toAbsolutePath().normalize().resolveSibling("server/world/datapacks/tp_refill");
            java.nio.file.Path data = pack.resolve("data/tptest");
            java.nio.file.Files.createDirectories(data.resolve("advancement"));
            java.nio.file.Files.createDirectories(data.resolve("function"));
            java.nio.file.Files.writeString(pack.resolve("pack.mcmeta"),
                "{\"pack\":{\"description\":\"refill\",\"min_format\":88,\"max_format\":200}}");
            java.nio.file.Files.writeString(data.resolve("advancement/refill.json"),
                "{\"criteria\":{\"p\":{\"trigger\":\"minecraft:placed_block\"}},\"rewards\":{\"function\":\"tptest:refill\"}}");
            java.nio.file.Files.writeString(data.resolve("function/refill.mcfunction"),
                "advancement revoke @s only tptest:refill\n"
                    + "execute if items entity @s weapon.mainhand stone[count=1] run function tptest:move\n");
            java.nio.file.Files.writeString(data.resolve("function/move.mcfunction"),
                "item replace entity @s weapon.mainhand from entity @s inventory.2\nitem replace entity @s inventory.2 with air\n");
        } catch (java.io.IOException e) {
            throw new java.io.UncheckedIOException(e);
        }
    }

    /** Quick stack: a key press, the inventory button, a trapped chest, a barrel, a locked slot, an abort. */
    static Script buildRefillSneak() {
        Script s = new Script();
        createWorld(s);
        s.run(mc -> mc.options.keyShift.setDown(true))
            .waitTicks(6)
            .check("refill-sneak: the player is sneaking", mc -> mc.player.isSecondaryUseActive() ? null : "not sneaking");
        String[] targets = {"ground", "table", "chest"};
        for (boolean palette : new boolean[] {false, true}) {
            for (String target : targets) {
                String tag = "refill-sneak " + (palette ? "palette " : "") + target + ": ";
                resetInventory(s, inv -> {
                    inv.setItem(0, new ItemStack(Items.STONE, 1));
                    inv.setItem(20, new ItemStack(Items.STONE, 40));
                    inv.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
                    inv.setItem(21, new ItemStack(Items.COBBLESTONE, 40));
                });
                s.server(server -> {
                        if (target.equals("table")) server.overworld().setBlock(ground.offset(0, 1, 2), Blocks.CRAFTING_TABLE.defaultBlockState(), 3);
                        if (target.equals("chest")) server.overworld().setBlock(ground.offset(0, 1, 2), Blocks.CHEST.defaultBlockState(), 3);
                    })
                    .waitTicks(5);
                select(s, 0);
                s.run(mc -> {
                    Palette.clear();
                    TidyConfig.get().randomSpread = false;
                    io.github.profetgit.tidypockets.palette.RandomPlace.rng = () -> 0.9;
                    if (palette) {
                        Palette.toggle(0, mc.player.getInventory().getItem(0));
                        Palette.toggle(1, mc.player.getInventory().getItem(1));
                    }
                }).waitTicks(3);
                int slot = palette ? 1 : 0;
                s.run(mc -> {
                        BlockPos at = target.equals("ground") ? ground.offset(0, 0, 2) : ground.offset(0, 1, 2);
                        mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(at));
                    })
                    .waitTicks(40)
                    .check(tag + "hotbar stack refilled and stays", mc -> {
                        String a = inv(mc, slot, slot == 1 ? Items.COBBLESTONE : Items.STONE, 40);
                        return a != null ? a : inv(mc, slot == 1 ? 21 : 20, null, 0);
                    })
                    .check(tag + "still sneaking", mc -> mc.player.isSecondaryUseActive() ? null : "not sneaking")
                    .server(Scenarios::snapshotPlayer)
                    .check(tag + "server agrees", Scenarios::serverMatches)
                    .capture("refill-sneak-" + (palette ? "palette-" : "") + target, 1);
                if (target.equals("chest")) s.run(mc -> mc.player.closeContainer()).waitTicks(3);
            }
        }
        resetInventory(s, inv -> {
            inv.setItem(0, new ItemStack(Items.STONE, 1));
            inv.setItem(20, new ItemStack(Items.STONE, 40));
        });
        select(s, 0);
        s.run(mc -> Palette.clear());
        for (int dx = -3; dx <= 3; dx++) {
            int x = dx;
            s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(ground.offset(x, 0, 2)))).waitTicks(x == -3 ? 4 : 1);
        }
        s.waitTicks(40)
            .check("refill-sneak rapid: 7 placed, 34 left in the hotbar slot", mc -> {
                String a = inv(mc, 0, Items.STONE, 34);
                return a != null ? a : inv(mc, 20, null, 0);
            })
            .server(Scenarios::snapshotPlayer)
            .check("refill-sneak rapid: server agrees", Scenarios::serverMatches);
        s.run(mc -> {
            mc.options.keyShift.setDown(false);
            io.github.profetgit.tidypockets.palette.RandomPlace.rng = null;
            Palette.clear();
        }).waitTicks(3);
        return s;
    }

    static Script buildQuickStack() {
        Script s = new Script();
        createWorld(s);
        resetInventory(s, inv -> {
            inv.setItem(10, new ItemStack(Items.STONE, 20));
            inv.setItem(11, new ItemStack(Items.DIRT, 5));
            inv.setItem(12, new ItemStack(Items.TORCH, 10));
            inv.setItem(13, new ItemStack(Items.BREAD, 3));
            inv.setItem(14, new ItemStack(Items.APPLE, 4));
            inv.setItem(15, new ItemStack(Items.STONE, 7));
            inv.setItem(16, new ItemStack(Items.STONE, 9));
            inv.setItem(0, new ItemStack(Items.STONE, 30));
        });
        s.run(mc -> SlotLocks.toggle(16, mc.player.getInventory().getItem(16)))
            .server(server -> {
                ServerLevel level = server.overworld();
                level.setBlock(ground.offset(-2, 1, 2), Blocks.CHEST.defaultBlockState(), 3);
                level.setBlock(ground.offset(2, 1, 2), Blocks.TRAPPED_CHEST.defaultBlockState(), 3);
                level.setBlock(ground.offset(0, 1, 3), Blocks.BARREL.defaultBlockState(), 3);
                level.setBlock(ground.offset(0, 1, 20), Blocks.CHEST.defaultBlockState(), 3);
                containerAt(level, ground.offset(-2, 1, 2)).setItem(0, new ItemStack(Items.STONE, 1));
                containerAt(level, ground.offset(-2, 1, 2)).setItem(1, new ItemStack(Items.DIRT, 1));
                containerAt(level, ground.offset(2, 1, 2)).setItem(0, new ItemStack(Items.TORCH, 1));
                containerAt(level, ground.offset(0, 1, 3)).setItem(0, new ItemStack(Items.BREAD, 1));
                containerAt(level, ground.offset(0, 1, 20)).setItem(0, new ItemStack(Items.APPLE, 1));
            })
            .waitTicks(10)
            .run(mc -> {
                qsSawScreen = qsStarted = false;
                TidyConfig.get().quickStackTrapped = false;
                net.minecraft.client.KeyMapping.click(((io.github.profetgit.tidypockets.mixin.KeyMappingAccessor) io.github.profetgit.tidypockets.input.Keys.QUICK_STACK).tidypockets$key());
            })
            .capture("quickstack-key", 30)
            .until("quick stack to finish", 400, Scenarios::qsDone)
            .waitTicks(10)
            .check("quickstack key: screen never shown", mc -> qsSawScreen ? "a screen was open during the run" : null)
            .check("quickstack key: matching stacks moved, rest stays", mc -> {
                Inventory inv = mc.player.getInventory();
                if (!inv.getItem(10).isEmpty() || !inv.getItem(15).isEmpty() || !inv.getItem(11).isEmpty() || !inv.getItem(13).isEmpty()) return dump(mc);
                if (inv.getItem(12).getCount() != 10) return "torch moved into a trapped chest: " + dump(mc);
                if (inv.getItem(14).getCount() != 4) return "apple moved: " + dump(mc);
                if (inv.getItem(16).getCount() != 9) return "locked stone moved: " + dump(mc);
                return inv.getItem(0).getCount() == 30 ? null : "hotbar touched: " + dump(mc);
            })
            .check("quickstack key: nothing left open, nothing carried", mc ->
                mc.player.containerMenu == mc.player.inventoryMenu && mc.player.containerMenu.getCarried().isEmpty() ? null : "menu " + mc.player.containerMenu)
            .server(server -> {
                ServerLevel level = server.overworld();
                qsServer[0] = countIn(containerAt(level, ground.offset(-2, 1, 2)), Items.STONE);
                qsServer[1] = countIn(containerAt(level, ground.offset(-2, 1, 2)), Items.DIRT);
                qsServer[2] = countIn(containerAt(level, ground.offset(2, 1, 2)), Items.TORCH);
                qsServer[3] = countIn(containerAt(level, ground.offset(0, 1, 3)), Items.BREAD);
                qsServer[4] = countIn(containerAt(level, ground.offset(0, 1, 20)), Items.APPLE);
                qsServerMenuOpen = player(server).containerMenu != player(server).inventoryMenu;
            })
            .check("quickstack key: the server's chests got the items", mc ->
                qsServer[0] == 28 && qsServer[1] == 6 && qsServer[3] == 4 ? null : Arrays.toString(qsServer))
            .check("quickstack key: trapped chest skipped, far chest untouched", mc -> qsServer[2] == 1 && qsServer[4] == 1 ? null : Arrays.toString(qsServer))
            .check("quickstack key: server side menu closed", mc -> qsServerMenuOpen ? "server still has a menu open" : null)
            // second run: the inventory button, trapped chests allowed
            .run(mc -> {
                TidyConfig.get().quickStackTrapped = true;
                mc.gui.setScreen(new InventoryScreen(mc.player));
            })
            .waitTicks(5)
            .capture("quickstack-inventory", 3)
            .waitTicks(3)
            .run(mc -> {
                qsSawScreen = qsStarted = false;
                pressButton(mc, "quickstack");
            })
            .until("quick stack to finish", 400, Scenarios::qsDone)
            .waitTicks(10)
            .check("quickstack button: screen never shown", mc -> qsSawScreen ? "a screen was open during the run" : null)
            .check("quickstack button: trapped chest filled when allowed", mc ->
                mc.player.getInventory().getItem(12).isEmpty() && mc.player.getInventory().getItem(14).getCount() == 4 ? null : dump(mc))
            .server(server -> qsServer[2] = countIn(containerAt(server.overworld(), ground.offset(2, 1, 2)), Items.TORCH))
            .check("quickstack button: server trapped chest has the torches", mc -> qsServer[2] == 11 ? null : Arrays.toString(qsServer))
            // hotbar option: matching hotbar stacks move too, only when it is on
            .run(mc -> {
                mc.gui.setScreen(null);
                mc.player.getInventory().setItem(2, new ItemStack(Items.DIRT, 3));
                TidyConfig.get().quickStackHotbar = true;
                qsSawScreen = qsStarted = false;
                net.minecraft.client.KeyMapping.click(((io.github.profetgit.tidypockets.mixin.KeyMappingAccessor) io.github.profetgit.tidypockets.input.Keys.QUICK_STACK).tidypockets$key());
            })
            .until("quick stack to finish", 400, Scenarios::qsDone)
            .waitTicks(10)
            .run(mc -> TidyConfig.get().quickStackHotbar = false)
            .check("quickstack hotbar: matching hotbar stacks moved", mc ->
                mc.player.getInventory().getItem(0).isEmpty() && mc.player.getInventory().getItem(2).isEmpty() ? null : dump(mc))
            // third run: nothing matches any more, then an interruption while a container is open
            .run(mc -> {
                TidyConfig.get().quickStackTrapped = false;
                mc.player.getInventory().setItem(20, new ItemStack(Items.BREAD, 2));
                qsSawScreen = qsStarted = false;
                net.minecraft.client.KeyMapping.click(((io.github.profetgit.tidypockets.mixin.KeyMappingAccessor) io.github.profetgit.tidypockets.input.Keys.QUICK_STACK).tidypockets$key());
            })
            .until("an open container", 200, mc -> mc.player.containerMenu != mc.player.inventoryMenu)
            .run(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)))
            .waitTicks(5)
            .check("quickstack interrupted: run stopped, menu closed", mc ->
                !io.github.profetgit.tidypockets.quickstack.QuickStackRunner.active() && mc.player.containerMenu == mc.player.inventoryMenu ? null
                    : "active=" + io.github.profetgit.tidypockets.quickstack.QuickStackRunner.active() + " menu " + mc.player.containerMenu)
            .run(mc -> mc.gui.setScreen(null))
            .waitTicks(5)
            .server(server -> qsServerMenuOpen = player(server).containerMenu != player(server).inventoryMenu)
            .check("quickstack interrupted: server menu closed too", mc -> qsServerMenuOpen ? "server still has a menu open" : null)
            .run(mc -> SlotLocks.toggle(16, ItemStack.EMPTY));
        return s;
    }

    /** Quick stack against a dedicated server: the harness sets blocks and items by console, this drives the key and times it. */
    static Script buildQuickStackRemote() {
        Script s = new Script();
        boolean safe = Boolean.getBoolean("tidypockets.qs.safe");
        int[] t0 = {0}, ticks = {0};
        s.until("items and chests from the server", 1200, mc -> mc.player.getInventory().getItem(10).is(Items.STONE)
                && mc.player.getInventory().getItem(18).is(Items.IRON_INGOT)
                && mc.level.getBlockState(new BlockPos(0, -60, 3)).is(Blocks.BARREL)
                && mc.level.getBlockState(new BlockPos(3, -60, -1)).getBlock() instanceof net.minecraft.world.level.block.ShulkerBoxBlock
                && mc.level.getBlockState(new BlockPos(-3, -60, -1)).is(Blocks.CHEST))
            .waitTicks(20)
            .run(mc -> {
                SlotLocks.toggle(16, mc.player.getInventory().getItem(16));
                TidyConfig.get().quickStackTrapped = false;
                TidyConfig.get().safeMode = safe;
                qsSawScreen = qsStarted = false;
                net.minecraft.client.KeyMapping.click(((io.github.profetgit.tidypockets.mixin.KeyMappingAccessor) io.github.profetgit.tidypockets.input.Keys.QUICK_STACK).tidypockets$key());
            })
            .until("quick stack to finish", 1200, mc -> {
                ticks[0]++;
                return qsDone(mc);
            })
            .run(mc -> {
                SelfTest.record("quickstack mp: ticks from key to done (safe=" + safe + ")", true, ticks[0] + " ticks");
                io.github.profetgit.tidypockets.TidyPockets.LOG.info("QS_TICKS {} safe={}", ticks[0], safe);
            })
            .waitTicks(20)
            .check("quickstack mp: screen never shown", mc -> qsSawScreen ? "a screen was open during the run" : null)
            .check("quickstack mp: nothing left open, nothing carried", mc ->
                mc.player.containerMenu == mc.player.inventoryMenu && mc.player.containerMenu.getCarried().isEmpty() ? null : "menu " + mc.player.containerMenu)
            .check("quickstack mp: client inventory after the run", mc -> {
                Inventory inv = mc.player.getInventory();
                for (int i : new int[] {10, 11, 13, 15, 17, 18}) if (!inv.getItem(i).isEmpty()) return "slot " + i + " still has " + inv.getItem(i) + ": " + dump(mc);
                if (inv.getItem(12).getCount() != 10 || inv.getItem(14).getCount() != 4) return "torch or apple changed: " + dump(mc);
                if (inv.getItem(16).getCount() != 9) return "locked stone moved: " + dump(mc);
                return inv.getItem(0).getCount() == 30 ? null : "hotbar touched: " + dump(mc);
            })
            .run(mc -> io.github.profetgit.tidypockets.TidyPockets.LOG.info("QS_DONE"))
            .waitTicks(400)
            .run(mc -> {
                TidyConfig.get().safeMode = false;
                SlotLocks.toggle(16, ItemStack.EMPTY);
            });
        return s;
    }

    private static boolean qsDone(Minecraft mc) {
        if (mc.gui.screen() != null) qsSawScreen = true;
        boolean on = io.github.profetgit.tidypockets.quickstack.QuickStackRunner.active();
        if (on) qsStarted = true;
        return qsStarted && !on;
    }

    /** The Profet Settings screen: contact-sheet captures at GUI scale 2, 3 and 4, then every option type through real mouse events. */
    private static String uiOpeningJson = "";

    static Script buildUi() {
        Script s = new Script();
        UiPreviews.atTitle(s);
        createWorld(s);
        //? if fabric {
        s.run(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)))
            .waitTicks(15)
            .check("ui: the Game Menu has exactly one golem button", mc -> {
                long n = mc.gui.screen().children().stream()
                    .filter(w -> w.getClass().getSimpleName().equals("GolemButton")).count();
                return n == 1 ? null : "golem buttons: " + n;
            })
            .capture("ui-0-options", 1)
            .waitTicks(3)
            .run(mc -> pressButton(optionsButton(mc)))
            .waitTicks(10)
            .check("ui: the golem button opens the hub", mc -> io.github.profetgit.tidypockets.config.ConfigScreens.isConfigScreen(mc.gui.screen()) ? null : "screen " + mc.gui.screen());
        //?}
        for (int gs : new int[] {2, 3, 4}) {
            s.run(mc -> {
                    mc.options.guiScale().set(gs);
                    io.github.profetgit.tidypockets.Compat.resizeGui(mc);
                    mc.gui.setScreen(io.github.profetgit.tidypockets.config.ConfigScreens.create(null));
                })
                .waitTicks(30)
                .run(mc -> SelfTest.record("ui layout gs" + gs, true, uiScreen(mc).debugLayout()))
                .capture("ui-gs" + gs + "-a-top", 1)
                .waitTicks(60)
                .capture("ui-gs" + gs + "-a2-sorted", 1)
                .waitTicks(6)
                .run(mc -> uiScreen(mc).debugScroll(200))
                .waitTicks(30)
                .capture("ui-gs" + gs + "-b-scrolled", 1)
                .waitTicks(6)
                .run(mc -> uiScreen(mc).debugScroll(100000))
                .waitTicks(30)
                .capture("ui-gs" + gs + "-c-end", 1)
                .waitTicks(6);
        }
        s.run(mc -> {
                mc.options.guiScale().set(Integer.getInteger("tidypockets.ui.gs", 2));
                io.github.profetgit.tidypockets.Compat.resizeGui(mc);
                TidyConfig.get().sortHotbar = false;
                TidyConfig.get().sortOrder = TidyConfig.SortOrder.CREATIVE;
                TidyConfig.get().protect = TidyConfig.Protect.ALL;
                TidyConfig.get().safeModeClicksPerTick = 8;
                TidyConfig.get().animSpeed = 1.0;
            })
            .waitTicks(10);
        s.run(mc -> uiScreen(mc).debugRevealRow("sortSound"))
            .waitTicks(6)
            .capture("ui-k-switch-rest", 1)
            .waitTicks(3)
            .run(mc -> {
                int[] p = uiScreen(mc).debugPoint("sortSound", -1f);
                uiScreen(mc).debugHover(p[0], p[1]);
            })
            .waitTicks(25)
            .capture("ui-l-switch-hover", 1)
            .waitTicks(3)
            .run(mc -> uiScreen(mc).debugHover(-1, -1));
        // the real input path: MouseHandler.onMove / onButton, as the OS delivers it
        for (boolean expect : new boolean[] {false, true}) {
            s.run(mc -> uiScreen(mc).debugRevealRow("sortSound"))
                .waitTicks(4)
                .run(mc -> {
                    int[] p = uiScreen(mc).debugPoint("sortSound", -1f);
                    realClick(mc, p[0], p[1]);
                })
                .waitTicks(10)
                .capture("ui-m-after-click-" + expect, 1)
                .waitTicks(3)
                .check("ui: a real mouse click toggles a switch (" + expect + ")", mc -> TidyConfig.get().sortSound == expect ? null : "sortSound " + TidyConfig.get().sortSound);
        }
        s.run(mc -> uiScreen(mc).debugRevealRow("sortOrder"))
            .waitTicks(4)
            .run(mc -> {
                int[] p = uiScreen(mc).debugPoint("sortOrder", 0.5f);
                realClick(mc, p[0], p[1]);
            })
            .waitTicks(10)
            .check("ui: a real mouse click steps a choice with its arrow", mc -> TidyConfig.get().sortOrder == TidyConfig.SortOrder.NAME ? null : "sortOrder " + TidyConfig.get().sortOrder)
            .waitTicks(2);
        uiClick(s, "sortOrder", 0.1f);
        s.check("ui: the left arrow steps back", mc -> TidyConfig.get().sortOrder == TidyConfig.SortOrder.CREATIVE ? null : "sortOrder " + TidyConfig.get().sortOrder);
        uiClick(s, "sortHotbar", -1f);
        s.check("ui: switch writes the config", mc -> TidyConfig.get().sortHotbar ? null : "sortHotbar still false")
            .waitTicks(20)
            .capture("ui-d-switch", 1)
            .waitTicks(3);
        uiClick(s, "sortOrder", 0.5f);
        s.check("ui: choice arrows write the config", mc -> TidyConfig.get().sortOrder == TidyConfig.SortOrder.NAME ? null : "sortOrder " + TidyConfig.get().sortOrder);
        uiClick(s, "protect", 0.1f);
        s.check("ui: the left arrow wraps around to the last option", mc -> TidyConfig.get().protect == TidyConfig.Protect.OFF ? null : "protect " + TidyConfig.get().protect);
        uiClick(s, "safeModeClicksPerTick", 0.5f);
        s.check("ui: slider click sets the value", mc -> {
            int v = TidyConfig.get().safeModeClicksPerTick;
            return v >= 31 && v <= 34 ? null : "value " + v;
        });
        s.run(mc -> {
                var scr = uiScreen(mc);
                int[] a = scr.debugPoint("safeModeClicksPerTick", 0.5f), b = scr.debugPoint("safeModeClicksPerTick", 1f);
                scr.debugPress(a[0], a[1]);
                scr.debugDrag(b[0] + 30, b[1]);
                scr.debugRelease(b[0] + 30, b[1]);
            })
            .waitTicks(20)
            .check("ui: slider drag reaches the maximum", mc -> TidyConfig.get().safeModeClicksPerTick == 64 ? null : "value " + TidyConfig.get().safeModeClicksPerTick);
        uiClick(s, "animSpeed", 0f);
        s.check("ui: animation speed slider writes the double", mc -> TidyConfig.get().animSpeed == 0.0 ? null : "animSpeed " + TidyConfig.get().animSpeed)
            .waitTicks(20)
            .capture("ui-e-changed-rows", 1)
            .waitTicks(3)
            .run(mc -> {
                var scr = uiScreen(mc);
                scr.debugRevealRow("animSpeed");
            })
            .waitTicks(10)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugReset("animSpeed");
                if (p == null) throw new IllegalStateException("no reset arrow");
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(10)
            .check("ui: reset arrow restores the default", mc -> TidyConfig.get().animSpeed == 1.0 ? null : "animSpeed " + TidyConfig.get().animSpeed)
            .check("ui: the file holds the changes", mc -> {
                try {
                    String f = java.nio.file.Files.readString(io.github.profetgit.tidypockets.TidyPockets.platform().configDir().resolve("tidypockets.json"));
                    return f.contains("\"sortHotbar\": true") && f.contains("\"sortOrder\": \"NAME\"") && f.contains("\"protect\": \"OFF\"")
                        && f.contains("\"safeModeClicksPerTick\": 64") && f.contains("\"animSpeed\": 1.0") ? null : f;
                } catch (java.io.IOException e) {
                    return e.toString();
                }
            })
            .run(mc -> uiScreen(mc).debugScroll(0))
            .waitTicks(10)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugPreset(0);
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(8)
            .capture("ui-f-preset-flash", 1)
            .waitTicks(3)
            .waitTicks(30)
            .check("ui: Quick setup Off switches sorting and refill off", mc -> !TidyConfig.get().sortEnabled && !TidyConfig.get().refillEnabled ? null : "still on")
            .capture("ui-g-preset-off", 1)
            .waitTicks(3)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugPreset(2);
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(20)
            .check("ui: Quick setup Default restores the defaults", mc -> {
                TidyConfig d = new TidyConfig();
                TidyConfig c = TidyConfig.get();
                return c.sortEnabled == d.sortEnabled && c.sortHotbar == d.sortHotbar && c.sortOrder == d.sortOrder && c.protect == d.protect
                    && c.safeModeClicksPerTick == d.safeModeClicksPerTick ? null : "differs";
            });
        uiClick(s, "wheelInvert", -1f);
        s.run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugChangedButton();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(30)
            .check("ui: Changed filter keeps only changed rows", mc -> uiScreen(mc).debugItemCount() <= 3 ? null : "items " + uiScreen(mc).debugItemCount())
            .capture("ui-h-changed-filter", 1)
            .waitTicks(3)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugChangedButton();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(20)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugMenu();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(30)
            .capture("ui-j-menu", 1)
            .waitTicks(3)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugMenuItem(0);
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(10)
            .check("ui: Reset this mod restores wheelInvert", mc -> !TidyConfig.get().wheelInvert ? null : "still set")
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugDone();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(10)
            .check("ui: Done closes the screen", mc -> mc.gui.screen() == null ? null : "screen " + mc.gui.screen());
        s.run(mc -> {
                uiOpeningJson = new com.google.gson.Gson().toJson(TidyConfig.get());
                mc.gui.setScreen(io.github.profetgit.tidypockets.config.ConfigScreens.create(null));
            })
            .waitTicks(30);
        uiClick(s, "sortSound", -1f);
        uiClick(s, "wheelInvert", -1f);
        s.check("ui: options changed before Cancel", mc -> !uiOpeningJson.equals(new com.google.gson.Gson().toJson(TidyConfig.get())) ? null : "nothing changed")
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugCancel();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(10)
            .check("ui: Cancel puts every option back", mc -> uiOpeningJson.equals(new com.google.gson.Gson().toJson(TidyConfig.get())) ? null : "config " + new com.google.gson.Gson().toJson(TidyConfig.get()))
            .check("ui: Cancel closes the screen", mc -> mc.gui.screen() == null ? null : "screen " + mc.gui.screen());
        java.util.List<java.net.URI> bugUrls = new java.util.ArrayList<>();
        java.util.function.Consumer<java.net.URI>[] prevOpener = new java.util.function.Consumer[1];
        s.run(mc -> {
                mc.gui.setScreen(io.github.profetgit.tidypockets.config.ConfigScreens.create(null));
                prevOpener[0] = io.github.profetgit.profetsettings.ProfetSettings.uriOpener;
                io.github.profetgit.profetsettings.ProfetSettings.reportEndpoint = ""; // never file real issues from tests
                io.github.profetgit.profetsettings.ProfetSettings.uriOpener = bugUrls::add;
                bugUrls.clear();
            })
            .waitTicks(20)
            .check("ui: Report bug button is present", mc -> uiScreen(mc).debugBugButton() != null ? null : "missing bug button")
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugBugButton();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(15)
            .check("ui: Bug report modal opens", mc -> uiScreen(mc).debugBugModalOpen() ? null : "modal closed")
            .run(mc -> {
                var scr = uiScreen(mc);
                scr.debugSetBugDraft("Sort issue", "Items did not sort.");
                int[] p = scr.debugBugSend();
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(10)
            .check("ui: Bug report opens tidy-pockets GitHub issue URL", mc -> {
                io.github.profetgit.profetsettings.ProfetSettings.uriOpener = prevOpener[0];
                if (bugUrls.size() != 1) return "urls=" + bugUrls.size();
                String u = bugUrls.get(0).toString();
                if (!u.startsWith("https://github.com/ProfetGit/tidy-pockets/issues/new?")) return "url=" + u;
                if (!u.contains("Sort%20issue")) return "missing title: " + u;
                return null;
            })
            .run(mc -> uiScreen(mc).onClose())
            .waitTicks(5);
        UiPreviews.add(s);
        return s;
    }

    private static void pressButton(net.minecraft.client.gui.components.Button b) {
        //? if >=26.4 {
        /*b.onPress(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN, 0, 0, false));
        *///?} else if >=1.21.9 {
        b.onPress(new net.minecraft.client.input.KeyEvent(com.mojang.blaze3d.platform.InputConstants.KEY_RETURN, 0, 0));
        //?} else {
        /*b.onPress();
        *///?}
    }

    //? if fabric {
    private static net.minecraft.client.gui.components.Button optionsButton(Minecraft mc) {
        for (var w : mc.gui.screen().children()) {
            if (w instanceof net.minecraft.client.gui.components.Button b && b.getClass().getSimpleName().equals("GolemButton")) return b;
        }
        return null;
    }
    //?}

    // through MouseHandler on 26.3, where its input methods are public; before it the screen's own press and release
    private static void realClick(Minecraft mc, int guiX, int guiY) {
        //? if >=26.3 {
        var w = mc.getWindow();
        double px = guiX * (double) w.getScreenWidth() / w.getGuiScaledWidth(), py = guiY * (double) w.getScreenHeight() / w.getGuiScaledHeight();
        mc.mouseHandler.onMove(w.handle(), px, py, 0, 0);
        mc.mouseHandler.onButton(w.handle(), new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0), 1);
        mc.mouseHandler.onButton(w.handle(), new net.minecraft.client.input.MouseButtonInfo(com.mojang.blaze3d.platform.InputConstants.MOUSE_BUTTON_LEFT, 0), 0);
        //?} else {
        /*uiScreen(mc).debugPress(guiX, guiY);
        uiScreen(mc).debugRelease(guiX, guiY);
        *///?}
    }

    private static io.github.profetgit.profetsettings.ProfetSettingsScreen uiScreen(Minecraft mc) {
        return (io.github.profetgit.profetsettings.ProfetSettingsScreen) mc.gui.screen();
    }

    private static void uiClick(Script s, String key, float frac) {
        s.run(mc -> uiScreen(mc).debugRevealRow(key))
            .waitTicks(4)
            .run(mc -> {
                var scr = uiScreen(mc);
                int[] p = scr.debugPoint(key, frac);
                if (p == null) throw new IllegalStateException("no control for " + key);
                scr.debugPress(p[0], p[1]);
                scr.debugRelease(p[0], p[1]);
            })
            .waitTicks(25);
    }

    private static String buttonsFollowScreen(Minecraft mc) {
        AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) scr;
        int want = a.tidypockets$left() + a.tidypockets$width() - 18;
        for (var child : scr.children()) {
            if (child instanceof net.minecraft.client.gui.components.ImageButton b
                && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().equals("tidypockets.button.quickstack")) {
                return b.getX() == want && b.getY() == a.tidypockets$top() + 4 ? null : "quickstack button at " + b.getX() + "," + b.getY() + ", want " + want + "," + (a.tidypockets$top() + 4) + " (leftPos " + a.tidypockets$left() + ")";
            }
        }
        return "no quickstack button";
    }

    private static void toggleRecipeBook(Minecraft mc) {
        AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) scr;
        for (var child : scr.children()) {
            if (child instanceof net.minecraft.client.gui.components.ImageButton b && b.getX() == a.tidypockets$left() + 104) {
                io.github.profetgit.tidypockets.input.MouseEvt e = new io.github.profetgit.tidypockets.input.MouseEvt(b.getX() + 5, b.getY() + 5, LEFT, 0);
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
                return;
            }
        }
        throw new IllegalStateException("no recipe book button");
    }

    private static void probeCreativeGrid(Minecraft mc) {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) mc.gui.screen();
        int k = (int) mc.getWindow().getGuiScale();
        SelfTest.startProbe((a.tidypockets$left() + 9) * k, (a.tidypockets$top() + 18) * k, 162 * k, 90 * k);
    }

    private static String gridNeverEmpties(List<Integer> counts) {
        if (counts.size() < 4) return "only " + counts.size() + " frames " + counts;
        int base = Math.min(counts.get(0), counts.get(counts.size() - 1));
        int min = counts.stream().mapToInt(Integer::intValue).min().getAsInt();
        return min >= base * 0.9 ? null : "item pixels per frame " + counts + ", min " + min + " of " + base;
    }

    /** Scrolling the creative item grid: items slide, they never vanish mid-slide. */
    static Script buildCreativeSlide() {
        Script s = new Script();
        createWorld(s);
        s.server(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode creative @a"))
            .waitTicks(10);
        openCreative(s, CreativeModeTab.Type.CATEGORY);
        for (int dir : new int[] {-1, 1, -1}) {
            List<Integer>[] counts = new List[1];
            s.waitTicks(20)
                .run(Scenarios::probeCreativeGrid)
                .capture("creativeslide" + dir, 12)
                .waitTicks(4)
                .run(mc -> io.github.profetgit.tidypockets.Compat.mouseScrolled(mc.gui.screen(), 213, 100, 0, dir))
                .waitTicks(14)
                .run(mc -> counts[0] = SelfTest.stopProbe())
                .check("creativeslide: items stay visible while scrolling " + (dir < 0 ? "down" : "up"), mc -> gridNeverEmpties(counts[0]));
        }
        s.run(mc -> mc.player.closeContainer())
            .server(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode survival @a"))
            .waitTicks(5);
        return s;
    }

    private static List<ItemStack> mainCopy(Minecraft mc) {
        List<ItemStack> out = new ArrayList<>();
        for (Slot sl : mainSlots(mc)) out.add(sl.getItem().copy());
        return out;
    }

    private static String sameStacks(List<ItemStack> a, List<ItemStack> b) {
        for (int i = 0; i < a.size(); i++) if (!ItemStack.matches(a.get(i), b.get(i))) return "slot " + i + ": " + a.get(i) + " -> " + b.get(i);
        return null;
    }

    private static String mainSorted(Minecraft mc) {
        List<Slot> main = mainSlots(mc);
        return ClickPlanner.plan(StackKeys.read(main), new boolean[main.size()]).clicks().isEmpty() ? null : "main inventory is not sorted";
    }

    /** A failure while planning a sort never escapes into the game: nothing is sent, and the next sort works. */
    static Script buildSortGuard() {
        Script s = new Script();
        List<ItemStack>[] before = new List[1];
        createWorld(s);
        s.server(server -> {
                Inventory inv = player(server).getInventory();
                inv.clearContent();
                fill(inv, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE, 21, 0.75, false);
            })
            .waitTicks(10)
            .run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)))
            .until("inventory screen", 100, mc -> mc.gui.screen() instanceof InventoryScreen)
            .waitTicks(5)
            .check("sortguard: inventory starts unsorted", mc -> mainSorted(mc) == null ? "already sorted" : null)
            .run(mc -> {
                before[0] = mainCopy(mc);
                io.github.profetgit.tidypockets.sort.SortAction.testFail = true;
                click(mc, mainSlots(mc).get(5), MIDDLE);
                io.github.profetgit.tidypockets.sort.SortAction.testFail = false;
            })
            .waitTicks(10)
            .check("sortguard: failing plan leaves the inventory unchanged", mc -> sameStacks(before[0], mainCopy(mc)))
            .check("sortguard: screen still open", mc -> mc.gui.screen() instanceof InventoryScreen ? null : "screen closed")
            .run(mc -> {
                io.github.profetgit.tidypockets.inv.StackKeys.testFail = true;
                io.github.profetgit.tidypockets.inv.StackKeys.forceRebuild();
                click(mc, mainSlots(mc).get(5), MIDDLE);
                io.github.profetgit.tidypockets.inv.StackKeys.testFail = false;
            })
            .waitTicks(15)
            .check("sortguard: failing creative order falls back and still sorts", mc -> mainSorted(mc))
            .server(server -> {
                Inventory inv = player(server).getInventory();
                inv.clearContent();
                fill(inv, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE, 22, 0.75, false);
            })
            .waitTicks(10)
            .run(mc -> {
                io.github.profetgit.tidypockets.inv.StackKeys.forceRebuild();
                click(mc, mainSlots(mc).get(5), MIDDLE);
            })
            .waitTicks(15)
            .check("sortguard: a normal sort works afterwards", mc -> mainSorted(mc))
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5);
        return s;
    }

    /** Opening and closing the recipe book moves the inventory panel; the mod's buttons move with it. */
    static Script buildRecipeBook() {
        Script s = new Script();
        createWorld(s);
        s.run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)))
            .waitTicks(5)
            .check("recipebook: button on the closed panel", Scenarios::buttonsFollowScreen)
            .capture("recipebook-closed", 3)
            .run(Scenarios::toggleRecipeBook)
            .waitTicks(10)
            .capture("recipebook-open", 3)
            .check("recipebook: button follows the panel when the book opens", Scenarios::buttonsFollowScreen)
            .run(Scenarios::toggleRecipeBook)
            .waitTicks(10)
            .check("recipebook: button follows the panel when the book closes", Scenarios::buttonsFollowScreen)
            .run(mc -> mc.gui.setScreen(null));
        return s;
    }

    /** Menu classes of its own, so {@link Inv#isStorage} reads them as a mod's. */
    private static final class FakeMenu extends AbstractContainerMenu {
        FakeMenu() {
            super(null, 0);
        }

        FakeMenu slot(Slot slot) {
            addSlot(slot);
            return this;
        }

        FakeMenu grid(Container c, int from, int cols, int rows, int x, int y) {
            for (int i = 0; i < cols * rows; i++) slot(plainSlot(c, from + i, x + i % cols * 18, y + i / cols * 18));
            return this;
        }

        @Override
        public ItemStack quickMoveStack(net.minecraft.world.entity.player.Player player, int index) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(net.minecraft.world.entity.player.Player player) {
            return true;
        }
    }

    private static Slot plainSlot(Container c, int index, int x, int y) {
        //? if <26.4 {
        return new Slot(c, index, x, y);
        //?} else {
        /*return new Slot(c, index, x, y, Slot.Section.CONTAINER);
        *///?}
    }

    private static void fakeMenu(Script s, String name, boolean storage, java.util.function.Function<Minecraft, FakeMenu> menu) {
        s.check("modded: " + name + (storage ? " is storage" : " is not storage"),
            mc -> Inv.isStorage(menu.apply(mc)) == storage ? null : "isStorage " + !storage);
    }

    private static void fakeMenus(Script s) {
        fakeMenu(s, "9x3 grid", true, mc -> new FakeMenu().grid(new SimpleContainer(27), 0, 9, 3, 8, 18));
        fakeMenu(s, "14x9 grid with the player inventory", true, mc -> new FakeMenu().grid(new SimpleContainer(126), 0, 14, 9, 8, 18)
            .grid(mc.player.getInventory(), 9, 9, 3, 53, 194));
        fakeMenu(s, "three-slot machine", false, mc -> new FakeMenu().grid(new SimpleContainer(3), 0, 1, 3, 56, 17));
        fakeMenu(s, "3x3 machine grid", false, mc -> new FakeMenu().grid(new SimpleContainer(9), 0, 3, 3, 62, 17));
        fakeMenu(s, "27 slots in an irregular layout", false, mc -> new FakeMenu().grid(new SimpleContainer(27), 0, 9, 2, 8, 18)
            .grid(new SimpleContainer(27), 18, 9, 1, 8, 62));
        fakeMenu(s, "grid plus upgrade slots", false, mc -> {
            SimpleContainer c = new SimpleContainer(31);
            return new FakeMenu().grid(c, 0, 9, 3, 8, 18).grid(c, 27, 1, 4, 180, 18);
        });
        fakeMenu(s, "grid over two containers", false, mc -> new FakeMenu().grid(new SimpleContainer(18), 0, 9, 2, 8, 18)
            .grid(new SimpleContainer(9), 0, 9, 1, 8, 54));
        fakeMenu(s, "grid in a result container", false, mc -> new FakeMenu().grid(new net.minecraft.world.inventory.ResultContainer() {
            @Override
            public int getContainerSize() {
                return 27;
            }
        }, 0, 9, 3, 8, 18));
        fakeMenu(s, "grid with oversized slots", false, mc -> {
            FakeMenu m = new FakeMenu();
            SimpleContainer c = new SimpleContainer(27);
            for (int i = 0; i < 27; i++) {
            //? if <26.4 {
            m.slot(new Slot(c, i, 8 + i % 9 * 18, 18 + i / 9 * 18) {
            //?} else {
            /*m.slot(new Slot(c, i, 8 + i % 9 * 18, 18 + i / 9 * 18, Slot.Section.CONTAINER) {
            *///?}
                @Override
                public int getMaxStackSize() {
                    return 1000;
                }
            });
            }
            return m;
        });
    }

    private static List<Slot> boxSlots(Minecraft mc) {
        List<Slot> out = new ArrayList<>();
        for (Slot sl : mc.player.containerMenu.slots) if (sl.container != mc.player.getInventory()) out.add(sl);
        return out;
    }

    private static List<net.minecraft.client.gui.components.AbstractWidget> modWidgets(Minecraft mc) {
        List<net.minecraft.client.gui.components.AbstractWidget> out = new ArrayList<>();
        for (var child : mc.gui.screen().children()) {
            if (child instanceof net.minecraft.client.gui.components.ImageButton b
                && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().startsWith("tidypockets.button.")) out.add(b);
        }
        return out;
    }

    private static String modLayout(Minecraft mc) {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) mc.gui.screen();
        var buttons = modWidgets(mc);
        if (buttons.size() != 4) return buttons.size() + " of 4 buttons on " + mc.gui.screen().getClass().getName();
        int left = a.tidypockets$left(), top = a.tidypockets$top(), width = a.tidypockets$width();
        for (int i = 0; i < 4; i++) {
            var b = buttons.get(i);
            if (b.getX() != left + width - 18 - 12 * i || b.getY() != top + 4) {
                return "button " + i + " at " + b.getX() + "," + b.getY() + " panel " + left + "," + top + " width " + width;
            }
            for (Slot sl : mc.player.containerMenu.slots) {
                int sx = left + sl.x - 1, sy = top + sl.y - 1;
                if (b.getX() < sx + 18 && b.getX() + 11 > sx && b.getY() < sy + 18 && b.getY() + 11 > sy) return "button " + i + " covers a slot at " + sl.x + "," + sl.y;
            }
        }
        for (Slot sl : mc.player.containerMenu.slots) {
            if (sl.x < 0 || sl.x + 16 > width) return "panel width " + width + " does not hold the slot at " + sl.x;
        }
        return null;
    }

    private static void modServerView(Script s, BlockPos[] pos) {
        s.server(server -> {
            Container c = (Container) server.overworld().getBlockEntity(pos[0]);
            List<ItemStack> view = new ArrayList<>();
            for (int i = 0; i < c.getContainerSize(); i++) view.add(c.getItem(i).copy());
            serverView = view;
        });
    }

    /** A mod's storage block (-Dtidypockets.selftest.block=mod:id, the mod added to the run): buttons, sort, moves, search. */
    static Script buildModded() {
        Script s = new Script();
        createWorld(s);
        fakeMenus(s);
        String block = System.getProperty("tidypockets.selftest.block", "");
        if (block.isEmpty()) return s;
        BlockPos[] pos = new BlockPos[1];
        int[] far = {0};
        resetInventory(s, inv -> {
            inv.setItem(10, new ItemStack(Items.STONE, 20));
            inv.setItem(11, new ItemStack(Items.DIRT, 5));
            inv.setItem(14, new ItemStack(Items.APPLE, 4));
            inv.setItem(0, new ItemStack(Items.STONE, 30));
        });
        s.server(server -> {
                ServerPlayer p = player(server);
                ServerLevel level = server.overworld();
                pos[0] = p.blockPosition().offset(2, 0, -2);
                server.getCommands().performPrefixedCommand(server.createCommandSourceStack(),
                    "setblock " + pos[0].getX() + " " + pos[0].getY() + " " + pos[0].getZ() + " " + block);
                Container c = (Container) level.getBlockEntity(pos[0]);
                fill(c, 0, c.getContainerSize(), 31, 0.6, false);
                c.setItem(0, new ItemStack(Items.STONE, 1));
                c.setItem(c.getContainerSize() - 1, new ItemStack(Items.DIRT, 1));
                p.openMenu(level.getBlockState(pos[0]).getMenuProvider(level, pos[0]));
            })
            .until("modded storage screen", 200, mc -> mc.gui.screen() instanceof AbstractContainerScreen<?> && !boxSlots(mc).isEmpty())
            .waitTicks(20)
            .capture("modded-open", 1)
            .waitTicks(5)
            .check("modded: buttons on the panel, no slot covered", Scenarios::modLayout)
            .run(mc -> {
                List<Slot> slots = boxSlots(mc);
                expected = ClickPlanner.plan(StackKeys.read(slots), new boolean[slots.size()]).target();
                totalsBefore = totals(slots);
                contentPacketsReset();
                pressButton(mc, "sort");
            })
            .waitTicks(20);
        modServerView(s, pos);
        s.check("modded: sort button lays the grid out", mc -> Arrays.equals(StackKeys.read(boxSlots(mc)), expected) ? null : "layout differs from plan")
            .check("modded: sort conserves items", mc -> totals(boxSlots(mc)).equals(totalsBefore) ? null : "totals changed")
            .check("modded: sort, server agrees", mc -> compareServer(boxSlots(mc), serverView))
            .check("modded: sort, no resync", mc -> SelfTest.contentPackets == 0 ? null : SelfTest.contentPackets + " full resyncs")
            .capture("modded-sorted", 1)
            .waitTicks(5)
            .run(mc -> pressButton(mc, "deposit"))
            .waitTicks(20)
            .check("modded: deposit moves matching stacks only", mc -> {
                Inventory inv = mc.player.getInventory();
                return inv.getItem(10).isEmpty() && inv.getItem(11).isEmpty() && inv.getItem(14).getCount() == 4 && inv.getItem(0).getCount() == 30
                    ? null : "main 10=" + inv.getItem(10) + " 11=" + inv.getItem(11) + " 14=" + inv.getItem(14);
            })
            .run(mc -> pressButton(mc, "restock"))
            .waitTicks(20)
            .check("modded: restock tops up the hotbar", mc -> mc.player.getInventory().getItem(0).getCount() == 64 ? null
                : "hotbar 0 = " + mc.player.getInventory().getItem(0));
        modServerView(s, pos);
        s.check("modded: deposit and restock, server agrees", mc -> compareServer(boxSlots(mc), serverView))
            .run(mc -> scroll(mc, playerSlot(mc, 14), -1, true))
            .waitTicks(10)
            .check("modded: wheel moves a stack into the storage", mc -> mc.player.getInventory().getItem(14).isEmpty()
                && count(boxSlots(mc), Items.APPLE) == 4 ? null : "apple stayed: " + mc.player.getInventory().getItem(14))
            .run(mc -> {
                Slot slot = farthest(boxSlots(mc));
                far[0] = slot.index;
                scroll(mc, slot, -1, true);
            })
            .waitTicks(10)
            .check("modded: wheel moves a stack out of the far column", mc -> mc.player.containerMenu.getSlot(far[0]).hasItem()
                ? "still " + mc.player.containerMenu.getSlot(far[0]).getItem() : null);
        modServerView(s, pos);
        s.check("modded: wheel moves, server agrees", mc -> compareServer(boxSlots(mc), serverView))
            .run(mc -> {
                pressButton(mc, "search");
                if (mc.gui.screen().getFocused() instanceof net.minecraft.client.gui.components.EditBox box) box.setValue("torch");
            })
            .waitTicks(5)
            .check("modded: search box opens on screen", mc -> {
                if (!"torch".equals(io.github.profetgit.tidypockets.tools.ContainerTools.query((AbstractContainerScreen<?>) mc.gui.screen()))) return "no query";
                return mc.gui.screen().getFocused() instanceof net.minecraft.client.gui.components.EditBox box && box.getY() >= 0 ? null : "box off screen";
            })
            .capture("modded-search", 1)
            .waitTicks(5)
            .run(mc -> pressButton(mc, "search"))
            .run(mc -> {
                Slot first = boxSlots(mc).get(0);
                expected = ClickPlanner.plan(StackKeys.read(boxSlots(mc)), new boolean[boxSlots(mc).size()]).target();
                click(mc, first, MIDDLE);
            })
            .waitTicks(20)
            .check("modded: middle click sorts", mc -> Arrays.equals(StackKeys.read(boxSlots(mc)), expected) ? null : "layout differs from plan")
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5);
        return s;
    }

    private static Slot farthest(List<Slot> slots) {
        Slot far = null;
        for (Slot sl : slots) if (sl.hasItem() && (far == null || sl.x > far.x)) far = sl;
        return far;
    }

    /** With other inventory and recipe mods installed: sorting still works, overlaps are switched off, overlays stay put. */
    static Script buildCompat() {
        Script s = new Script();
        createWorld(s);
        var platform = io.github.profetgit.tidypockets.TidyPockets.platform();
        s.check("compat: mouse shortcuts yield to Mouse Tweaks",
                mc -> io.github.profetgit.tidypockets.config.Conflicts.mouse == platform.isModLoaded("mousetweaks") ? null : "flag wrong")
            .check("compat: item flight yields to Smooth Swapping",
                mc -> io.github.profetgit.tidypockets.config.Conflicts.fly == platform.isModLoaded("smoothswapping") ? null : "flag wrong")
            .waitTicks(100);
        sortChest(s, "compat-sort", 11, false, 0.7);
        s.capture("compat-pop", 20);
        openChest(s, new BlockPos(-2, 0, 2), c -> c.setItem(0, new ItemStack(Items.TORCH, 8)));
        s.waitTicks(10).run(mc -> mc.player.closeContainer()).waitTicks(5);
        return s;
    }

    /** Run with a resource pack that replaces the GUI shaders (--addon): look at the frames, mid-pop art stays whole. */
    static Script buildPackPop() {
        Script s = new Script();
        createWorld(s);
        boolean[] popped = {false};
        s.run(mc -> {
                TidyConfig.get().animSpeed = 0.1;
                TidyConfig.get().animAllScreens = true;
            })
            .capture("pack-pop", 45)
            .server(server -> {
                ServerPlayer p = player(server);
                ServerLevel level = server.overworld();
                BlockPos at = p.blockPosition().offset(2, 0, 2);
                level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
                p.openMenu(level.getBlockState(at).getMenuProvider(level, at));
            })
            .until("chest screen", 200, mc -> mc.gui.screen() instanceof ContainerScreen)
            .run(mc -> popped[0] = io.github.profetgit.tidypockets.anim.ScreenPop.popping())
            // before 1.21.6 the pop goes around the pack's shaders; later versions can't yet and leave it off
            .check("pack: the pack is seen", mc -> io.github.profetgit.tidypockets.config.Conflicts.guiShaders ? null : "flag off")
            .check("pack: the chest pops where it can", mc -> popped[0] != io.github.profetgit.tidypockets.Compat.HAS_PIP ? null
                : "popping " + popped[0])
            .waitTicks(60)
            .capture("pack-settled", 1)
            .waitTicks(5)
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5)
            .run(mc -> mc.gui.setScreen(io.github.profetgit.tidypockets.config.ConfigScreens.create(null)))
            .waitTicks(30);
        for (String key : new String[] {"sortHotbar", "refillEnabled", "containerButtons", "smoothScroll", "blurStrength"}) {
            s.run(mc -> uiScreen(mc).debugRevealRow(key))
                .waitTicks(8)
                .run(mc -> {
                    int[] p = uiScreen(mc).debugPoint(key, -1f);
                    uiScreen(mc).debugHover(p[0], p[1]);
                })
                .waitTicks(50)
                .capture("pack-preview-" + key, 1)
                .waitTicks(5);
        }
        // the same chest at the weakest and the strongest blur, with the pop long over
        for (int strength : new int[] {1, 10}) {
            s.run(mc -> {
                    mc.gui.setScreen(null);
                    TidyConfig.get().animSpeed = 1.0;
                    TidyConfig.get().blurStrength = strength;
                })
                .waitTicks(5)
                .server(server -> {
                    ServerPlayer p = player(server);
                    ServerLevel level = server.overworld();
                    BlockPos at = p.blockPosition().offset(2, 0, 2);
                    p.openMenu(level.getBlockState(at).getMenuProvider(level, at));
                })
                .until("chest screen", 200, mc -> mc.gui.screen() instanceof ContainerScreen)
                .waitTicks(20)
                .capture("blur-" + strength, 1)
                .waitTicks(5)
                .run(mc -> mc.player.closeContainer())
                .waitTicks(5);
        }
        // uncapped frames come faster than the old timer counts: every one of them must still be blurred
        if (!io.github.profetgit.tidypockets.Compat.HAS_MENU_BLUR) {
            everyFrameBlurred(s, "inventory", mc -> new InventoryScreen(mc.player));
            everyFrameBlurred(s, "game menu", mc -> new net.minecraft.client.gui.screens.PauseScreen(true));
        } else {
            s.run(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)))
                .waitTicks(20);
        }
        s.run(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.PauseScreen(true)))
            .waitTicks(10)
            .capture("blur-gamemenu", 1)
            .waitTicks(5)
            .run(mc -> mc.gui.setScreen(null));
        return s;
    }

    private static void everyFrameBlurred(Script s, String what,
            java.util.function.Function<Minecraft, net.minecraft.client.gui.screens.Screen> screen) {
        long[] at = new long[2];
        s.run(mc -> {
                mc.options.framerateLimit().set(260);
                mc.gui.setScreen(screen.apply(mc));
            })
            .waitTicks(10)
            .run(mc -> {
                at[0] = io.github.profetgit.tidypockets.anim.Ease.frames();
                at[1] = io.github.profetgit.tidypockets.anim.Blur.drawn;
            })
            .waitTicks(40)
            .check("blur: every frame of the " + what + " is blurred", mc -> {
                long frames = io.github.profetgit.tidypockets.anim.Ease.frames() - at[0];
                long blurs = io.github.profetgit.tidypockets.anim.Blur.drawn - at[1];
                SelfTest.record("blur: " + what + " frames", true, blurs + " blurs in " + frames + " frames");
                return Math.abs(frames - blurs) <= 1 ? null : blurs + " blurs in " + frames + " frames";
            })
            .run(mc -> mc.gui.setScreen(null))
            .waitTicks(5);
    }

    /** Against a real dedicated server over a socket: no integrated-server shortcuts, only commands and clicks. */
    static Script buildRemote() {
        Script s = new Script();
        remoteSort(s, "remote-sort", new BlockPos(2, 0, 0), false);
        remoteSort(s, "remote-sort-safe-mode", new BlockPos(-2, 0, 0), true);
        return s;
    }

    private static final String[] REMOTE_ITEMS = {"minecraft:dirt", "minecraft:stone", "minecraft:torch", "minecraft:bread",
        "minecraft:oak_log", "minecraft:bundle", "minecraft:diamond_pickaxe[damage=100]", "minecraft:ender_pearl", "minecraft:cobblestone"};

    private static void remoteSort(Script s, String name, BlockPos offset, boolean safe) {
        BlockPos[] pos = new BlockPos[1];
        s.run(mc -> {
                pos[0] = mc.player.blockPosition().offset(offset);
                BlockPos p = pos[0];
                String at = p.getX() + " " + p.getY() + " " + p.getZ();
                mc.player.connection.sendCommand("setblock " + at + " minecraft:chest replace");
                RandomSource r = RandomSource.create(offset.getX() + 99);
                for (int i = 0; i < 27; i++) {
                    if (r.nextFloat() < 0.3f) continue;
                    String item = REMOTE_ITEMS[r.nextInt(REMOTE_ITEMS.length)];
                    int max = item.contains("bundle") || item.contains("pickaxe") ? 1 : item.contains("pearl") ? 16 : 64;
                    mc.player.connection.sendCommand("item replace block " + at + " container." + i + " with " + item + " " + (1 + r.nextInt(max)));
                }
            })
            .waitTicks(20)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos[0]), Direction.UP, pos[0], false)))
            .until(name + " chest", 200, mc -> mc.gui.screen() instanceof ContainerScreen && !chestSlots(mc).isEmpty())
            .waitTicks(10)
            .run(mc -> {
                TidyConfig.get().safeMode = safe;
                List<Slot> slots = chestSlots(mc);
                expected = ClickPlanner.plan(StackKeys.read(slots), new boolean[slots.size()]).target();
                totalsBefore = totals(slots);
                contentPacketsReset();
            })
            .run(mc -> click(mc, chestSlots(mc).get(4), MIDDLE))
            .waitTicks(safe ? 40 : 20)
            .check(name + " layout", mc -> Arrays.equals(StackKeys.read(chestSlots(mc)), expected) ? null : "layout differs from plan")
            .check(name + " no resync", mc -> SelfTest.contentPackets == 0 ? null : SelfTest.contentPackets + " full resyncs")
            .run(mc -> {
                TidyConfig.get().safeMode = false;
                mc.player.closeContainer();
            })
            .waitTicks(10)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos[0]), Direction.UP, pos[0], false)))
            .until(name + " reopened", 200, mc -> mc.gui.screen() instanceof ContainerScreen && !chestSlots(mc).isEmpty())
            .waitTicks(10)
            .check(name + " server kept the sorted layout", mc -> Arrays.equals(StackKeys.read(chestSlots(mc)), expected)
                && totals(chestSlots(mc)).equals(totalsBefore) ? null : "server copy differs after reopening")
            .run(mc -> mc.player.closeContainer())
            .waitTicks(10);
    }

    private static void createWorld(Script s) {
        s.run(mc -> io.github.profetgit.tidypockets.Compat.createWorld(mc, "tptest-" + System.currentTimeMillis()))
            .until("world to load", 2400, mc -> mc.player != null && mc.level != null && mc.gui.screen() == null)
            .waitTicks(60);
    }

    private static ServerPlayer player(MinecraftServer server) {
        return server.getPlayerList().getPlayers().get(0);
    }

    private static List<ItemStack> pool() {
        List<ItemStack> p = new ArrayList<>();
        p.add(new ItemStack(Items.STONE, 64));
        p.add(new ItemStack(Items.COBBLESTONE, 64));
        p.add(new ItemStack(Items.DIRT, 64));
        p.add(new ItemStack(Items.OAK_LOG, 64));
        p.add(new ItemStack(Items.TORCH, 64));
        p.add(new ItemStack(Items.REDSTONE, 64));
        p.add(new ItemStack(Items.BREAD, 64));
        p.add(new ItemStack(Items.ENDER_PEARL, 16));
        p.add(new ItemStack(Items.EGG, 16));
        p.add(new ItemStack(Items.BUNDLE, 1));
        p.add(new ItemStack(Items.IRON_SWORD, 1));
        ItemStack pick = new ItemStack(Items.DIAMOND_PICKAXE, 1);
        io.github.profetgit.tidypockets.Compat.setDamage(pick, 100);
        p.add(pick);
        ItemStack named = new ItemStack(Items.COBBLESTONE, 64);
        io.github.profetgit.tidypockets.Compat.setCustomName(named, Component.literal("Special Cobble"));
        p.add(named);
        p.add(io.github.profetgit.tidypockets.Compat.potion(true));
        p.add(io.github.profetgit.tidypockets.Compat.potion(false));
        return p;
    }

    private static void fill(Container c, int from, int to, long seed, double fill, boolean bundleHeavy) {
        RandomSource r = RandomSource.create(seed);
        List<ItemStack> pool = pool();
        for (int i = from; i < to; i++) {
            if (r.nextDouble() > fill) {
                c.setItem(i, ItemStack.EMPTY);
                continue;
            }
            ItemStack t = bundleHeavy && r.nextInt(4) == 0 ? new ItemStack(Items.BUNDLE) : pool.get(r.nextInt(pool.size()));
            c.setItem(i, t.copyWithCount(1 + r.nextInt(t.getMaxStackSize())));
        }
    }

    private static void click(Minecraft mc, Slot slot, int button) {
        AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) scr;
        double x = a.tidypockets$left() + slot.x + 8, y = a.tidypockets$top() + slot.y + 8;
        io.github.profetgit.tidypockets.input.MouseEvt e = new io.github.profetgit.tidypockets.input.MouseEvt(x, y, button, 0);
        io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
        io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
    }

    private static Map<String, Integer> totals(List<Slot> slots) {
        Map<String, Integer> m = new HashMap<>();
        for (Slot s : slots) {
            ItemStack st = s.getItem();
            if (!st.isEmpty()) m.merge(st.getItem() + "" + io.github.profetgit.tidypockets.Compat.stackData(st), st.getCount(), Integer::sum);
        }
        return m;
    }

    private static String compareServer(List<Slot> clientSlots, List<ItemStack> server) {
        if (server == null || server.size() != clientSlots.size()) return "server view has " + (server == null ? 0 : server.size()) + " slots";
        for (int i = 0; i < server.size(); i++) {
            if (!ItemStack.matches(server.get(i), clientSlots.get(i).getItem())) {
                return "slot " + i + ": client " + clientSlots.get(i).getItem() + " server " + server.get(i);
            }
        }
        return null;
    }

    private static List<Slot> chestSlots(Minecraft mc) {
        AbstractContainerMenu menu = mc.player.containerMenu;
        return Inv.containerSlots(menu, mc.player);
    }

    private static String pad() {
        return io.github.profetgit.tidypockets.compat.ControlifyCompat.status();
    }

    /** Moves the cursor with the d-pad (Controlify snaps it slot to slot) until it rests on a slot matching {@code target}. */
    private static java.util.function.Predicate<Minecraft> padGoTo(java.util.function.Predicate<Slot> target) {
        int[] n = {0};
        return mc -> {
            if (!(mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?> c)) return false;
            Slot h = io.github.profetgit.tidypockets.Compat.hoveredSlot(c);
            if (h != null && target.test(h)) return true;
            if (n[0]++ % 8 != 0) return false;
            Slot goal = null;
            for (Slot sl : c.getMenu().slots) if (target.test(sl)) { goal = sl; break; }
            if (goal == null) throw new IllegalStateException("no slot matches the pad target");
            int dx = h == null ? 0 : goal.x - h.x, dy = h == null ? 1 : goal.y - h.y;
            String hat = Math.abs(dx) > Math.abs(dy) ? (dx > 0 ? "hat 1 0" : "hat -1 0") : (dy > 0 ? "hat 0 -1" : "hat 0 1");
            SelfTest.pad(hat);
            SelfTest.pad("wait 100");
            SelfTest.pad("hat 0 0");
            return false;
        };
    }

    static Script buildPad() {
        Script s = new Script();
        createWorld(s);
        s.until("controller connected", 200, mc -> io.github.profetgit.tidypockets.compat.ControlifyCompat.controllerReady())
            .run(mc -> {
                SelfTest.record("pad controller connected", true, pad());
                java.util.List<String> ids = io.github.profetgit.tidypockets.compat.ControlifyCompat.bindingIds();
                SelfTest.record("controlify lists only our 8 bindings, no automatic duplicates", ids.size() == 8, ids.toString());
                for (var key : io.github.profetgit.tidypockets.input.Keys.ALL) {
                    if (key == io.github.profetgit.tidypockets.input.Keys.SORT || key == io.github.profetgit.tidypockets.input.Keys.LOCK
                        || key == io.github.profetgit.tidypockets.input.Keys.PALETTE || key == io.github.profetgit.tidypockets.input.Keys.SEARCH
                        || key == io.github.profetgit.tidypockets.input.Keys.DEPOSIT || key == io.github.profetgit.tidypockets.input.Keys.RESTOCK
                        || key == io.github.profetgit.tidypockets.input.Keys.QUICK_STACK) {
                        java.util.List<String> c = io.github.profetgit.tidypockets.compat.ControlifyCompat.correlated(key);
                        SelfTest.record("key " + key.getName() + " maps to one binding", c.size() == 1 && c.get(0).startsWith("tidypockets:"), c.toString());
                    }
                }
                for (String[] b : new String[][] {{"lock", "right_shoulder"}, {"palette", "left_shoulder"}, {"search", "guide"},
                    {"deposit", "start"}, {"restock", "left_stick"}}) {
                    boolean ok = io.github.profetgit.tidypockets.compat.ControlifyCompat.bindForTest(b[0], "controlify:button/" + b[1]);
                    SelfTest.record("pad bound " + b[0], ok, b[1]);
                }
            });
        padSortChest(s);
        padLockAndPalette(s);
        padTools(s);
        return s;
    }

    /** The default bind: a right-stick click sorts the container under the cursor. */
    private static void padSortChest(Script s) {
        String name = "pad-sort-chest";
        openChest(s, new BlockPos(2, 0, 2), c -> fill(c, 0, c.getContainerSize(), 14, 0.8, false));
        s.waitTicks(20)
            .capture(name + "-clip", 480)
            .waitTicks(30)
            .run(mc -> {
                List<Slot> slots = chestSlots(mc);
                expected = ClickPlanner.plan(StackKeys.read(slots), new boolean[slots.size()]).target();
                totalsBefore = totals(slots);
                SelfTest.pad("axis lx 0.6");
            })
            .waitTicks(10)
            .run(mc -> SelfTest.pad("axis lx 0"))
            .until("pad cursor on a chest slot", 400, padGoTo(slot -> slot.container != Minecraft.getInstance().player.getInventory() && slot.index == 4))
            .waitTicks(30)
            .run(mc -> SelfTest.pad("tap rs 150"))
            .waitTicks(75)
            .check(name + " layout", mc -> {
                Stack[] after = StackKeys.read(chestSlots(mc));
                return Arrays.equals(after, expected) ? null : "layout differs from plan: " + pad();
            })
            .check(name + " items conserved", mc -> totals(chestSlots(mc)).equals(totalsBefore) ? null : "totals changed")
            .run(mc -> mc.player.closeContainer())
            .waitTicks(10);
    }

    /** Lock and Palette bound to shoulder buttons: pressed over a player slot. */
    private static void padLockAndPalette(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(12, new ItemStack(Items.EGG, 7));
            inv.setItem(0, new ItemStack(Items.DIRT, 20));
            inv.setItem(1, new ItemStack(Items.STONE, 20));
        });
        openChest(s, new BlockPos(-2, 0, 2), c -> c.setItem(0, new ItemStack(Items.TORCH, 8)));
        s.waitTicks(10)
            .capture("pad-lock-clip", 600)
            .waitTicks(30)
            .run(mc -> SelfTest.pad("axis lx 0.6"))
            .waitTicks(10)
            .run(mc -> SelfTest.pad("axis lx 0"))
            .until("pad cursor on the egg", 600, padGoTo(sl -> sl.getItem().is(Items.EGG)))
            .waitTicks(30)
            .run(mc -> SelfTest.pad("tap rb 150"))
            .waitTicks(40)
            .check("pad lock locks the slot under the cursor", mc -> SlotLocks.isLocked(12) ? null : "slot 12 not locked: " + pad())
            .run(mc -> SelfTest.pad("tap rb 150"))
            .waitTicks(40)
            .check("pad lock unlocks it again", mc -> !SlotLocks.isLocked(12) ? null : "still locked: " + pad())
            .until("pad cursor on the dirt", 600, padGoTo(sl -> sl.getItem().is(Items.DIRT)))
            .waitTicks(30)
            .run(mc -> SelfTest.pad("tap lb 150"))
            .waitTicks(60)
            .check("pad palette adds the hotbar block", mc -> io.github.profetgit.tidypockets.palette.Palette.has(0) ? null
                : "palette " + io.github.profetgit.tidypockets.palette.Palette.slots() + " " + pad())
            .run(mc -> {
                io.github.profetgit.tidypockets.palette.Palette.clear();
                mc.player.closeContainer();
            })
            .waitTicks(10);
    }

    /** Search, Deposit and Restock on bound buttons. */
    private static void padTools(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(10, new ItemStack(Items.STONE, 20));
            inv.setItem(11, new ItemStack(Items.DIRT, 5));
            inv.setItem(0, new ItemStack(Items.TORCH, 10));
        });
        openChest(s, new BlockPos(-2, 0, -2), c -> {
            c.setItem(0, new ItemStack(Items.STONE, 1));
            c.setItem(1, new ItemStack(Items.DIRT, 1));
            c.setItem(6, new ItemStack(Items.TORCH, 64));
        });
        s.run(mc -> SelfTest.pad("tap start 150"))
            .waitTicks(10)
            .check("pad deposit moves the matching stacks", mc -> {
                Inventory inv = mc.player.getInventory();
                return inv.getItem(10).isEmpty() && inv.getItem(11).isEmpty() ? null : dump(mc) + " " + pad();
            })
            .run(mc -> SelfTest.pad("tap ls 150"))
            .waitTicks(10)
            .check("pad restock tops the hotbar up", mc -> mc.player.getInventory().getItem(0).getCount() == 64 ? null : dump(mc) + " " + pad())
            .run(mc -> SelfTest.pad("tap guide 150"))
            .waitTicks(10)
            .check("pad search opens the search box", mc -> io.github.profetgit.tidypockets.tools.ContainerTools.searchOpen(
                (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen()) ? null : "search closed: " + pad())
            .run(mc -> mc.player.closeContainer())
            .waitTicks(10);
    }

    private static void sortChest(Script s, String name, long seed, boolean dbl, double fill) {
        sortChest(s, name, seed, dbl, fill, false);
    }

    /** {@code viaController}: the sort comes from Controlify's Sort binding instead of a middle click. */
    private static void sortChest(Script s, String name, long seed, boolean dbl, double fill, boolean viaController) {
        BlockPos[] pos = new BlockPos[1];
        s.server(server -> {
                ServerPlayer p = player(server);
                ServerLevel level = server.overworld();
                BlockPos base = p.blockPosition().offset(2, 0, (int) (seed % 5) * 2 - 4);
                pos[0] = base;
                BlockState left = Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH);
                if (dbl) {
                    level.setBlock(base, left.setValue(ChestBlock.TYPE, ChestType.LEFT), 3);
                    level.setBlock(base.east(), left.setValue(ChestBlock.TYPE, ChestType.RIGHT), 3);
                } else {
                    level.setBlock(base, left, 3);
                }
                BlockState st = level.getBlockState(base);
                Container c = ChestBlock.getContainer((ChestBlock) st.getBlock(), st, level, base, true);
                fill(c, 0, c.getContainerSize(), seed, fill, name.contains("bundles"));
                p.openMenu(st.getMenuProvider(level, base));
            })
            .until(name + " screen", 200, mc -> mc.gui.screen() instanceof ContainerScreen && !chestSlots(mc).isEmpty())
            .waitTicks(10)
            .run(mc -> {
                List<Slot> slots = chestSlots(mc);
                expected = ClickPlanner.plan(StackKeys.read(slots), new boolean[slots.size()]).target();
                totalsBefore = totals(slots);
                contentPacketsReset();
            })
            .waitTicks(viaController ? 30 : 0)
            .capture(viaController ? name + "-before" : name, viaController ? 2 : 24)
            .waitTicks(viaController ? 4 : 0)
            .run(mc -> {
                if (viaController) {
                    boolean ok = io.github.profetgit.tidypockets.compat.ControlifyCompat.press("sort",
                        (net.minecraft.client.gui.screens.inventory.AbstractContainerScreen<?>) mc.gui.screen(), chestSlots(mc).get(4));
                    SelfTest.record("controlify sort binding acted", ok, "");
                } else click(mc, chestSlots(mc).get(4), MIDDLE);
            })
            .waitTicks(10)
            .capture(name + "-after", 2)
            .server(server -> {
                BlockState st = server.overworld().getBlockState(pos[0]);
                Container c = ChestBlock.getContainer((ChestBlock) st.getBlock(), st, server.overworld(), pos[0], true);
                List<ItemStack> view = new ArrayList<>();
                for (int i = 0; i < c.getContainerSize(); i++) view.add(c.getItem(i).copy());
                serverView = view;
            })
            .check(name + " layout", mc -> {
                Stack[] after = StackKeys.read(chestSlots(mc));
                return Arrays.equals(after, expected) ? null : "layout differs from plan: " + Arrays.toString(after);
            })
            .check(name + " items conserved", mc -> totals(chestSlots(mc)).equals(totalsBefore) ? null : "totals changed")
            .check(name + " server agrees", mc -> compareServer(chestSlots(mc), serverView))
            .check(name + " no resync", mc -> SelfTest.contentPackets == 0 ? null : SelfTest.contentPackets + " full resyncs")
            .run(mc -> mc.player.closeContainer())
            .waitTicks(10);
    }

    private static void contentPacketsReset() {
        SelfTest.contentPackets = 0;
    }

    private static List<Slot> mainSlots(Minecraft mc) {
        return Inv.playerSlots(mc.player.containerMenu, mc.player, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE);
    }

    private static List<Slot> hotbar(Minecraft mc) {
        return Inv.playerSlots(mc.player.containerMenu, mc.player, 0, Inventory.SELECTION_SIZE);
    }

    private static void sortPlayer(Script s) {
        int[] lockedMain = {12, 20};
        s.server(server -> {
                ServerPlayer p = player(server);
                Inventory inv = p.getInventory();
                inv.clearContent();
                fill(inv, Inventory.SELECTION_SIZE, Inventory.INVENTORY_SIZE, 21, 0.75, false);
                inv.setItem(0, new ItemStack(Items.DIAMOND_PICKAXE));
                inv.setItem(12, new ItemStack(Items.EGG, 7));
                inv.setItem(20, new ItemStack(Items.REDSTONE, 9));
                inv.setItem(1, new ItemStack(Items.TORCH, 30));
                inv.setItem(2, new ItemStack(Items.BREAD, 5));
            })
            .waitTicks(10)
            .run(mc -> {
                for (int i : lockedMain) if (!SlotLocks.isLocked(i)) SlotLocks.toggle(i, mc.player.getInventory().getItem(i));
                if (!SlotLocks.isLocked(0)) SlotLocks.toggle(0, mc.player.getInventory().getItem(0));
            })
            .server(server -> {
                Inventory inv = player(server).getInventory();
                inv.setItem(30, inv.getItem(0).copy());
                inv.setItem(0, ItemStack.EMPTY);
            })
            .waitTicks(10)
            .run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)))
            .until("inventory screen", 100, mc -> mc.gui.screen() instanceof InventoryScreen)
            .waitTicks(5)
            .run(mc -> {
                lockedBefore = new ArrayList<>();
                for (int i : lockedMain) lockedBefore.add(mc.player.getInventory().getItem(i).copy());
                for (int i = 1; i < Inventory.SELECTION_SIZE; i++) lockedBefore.add(mc.player.getInventory().getItem(i).copy());
                contentPacketsReset();
            })
            .capture("sort-player", 24)
            .run(mc -> click(mc, mainSlots(mc).get(5), MIDDLE))
            .waitTicks(10)
            .check("sort-player locked slots kept", mc -> {
                List<ItemStack> now = new ArrayList<>();
                for (int i : lockedMain) now.add(mc.player.getInventory().getItem(i));
                for (int i = 1; i < Inventory.SELECTION_SIZE; i++) now.add(mc.player.getInventory().getItem(i));
                for (int i = 0; i < now.size(); i++) {
                    if (!ItemStack.matches(now.get(i), lockedBefore.get(i))) return "slot changed: " + lockedBefore.get(i) + " -> " + now.get(i);
                }
                return null;
            })
            .check("sort-player remembered hotbar item pulled back",
                mc -> mc.player.getInventory().getItem(0).is(Items.DIAMOND_PICKAXE) ? null : "hotbar 0 = " + mc.player.getInventory().getItem(0))
            .check("sort-player main sorted", mc -> {
                List<Slot> main = mainSlots(mc);
                boolean[] locked = new boolean[main.size()];
                for (int i = 0; i < locked.length; i++) locked[i] = SlotLocks.isLocked(main.get(i).getContainerSlot());
                Stack[] now = StackKeys.read(main);
                return ClickPlanner.plan(now, locked).clicks().isEmpty() ? null : "main inventory is not in sorted order";
            })
            .check("sort-player no resync", mc -> SelfTest.contentPackets == 0 ? null : SelfTest.contentPackets + " full resyncs")
            .run(mc -> {
                for (int i : lockedMain) SlotLocks.toggle(i, ItemStack.EMPTY);
                SlotLocks.toggle(0, ItemStack.EMPTY);
                mc.player.closeContainer();
            })
            .waitTicks(5);
    }

    private static BlockPos ground;

    private static void select(Script s, int slot) {
        s.run(mc -> mc.player.getInventory().setSelectedSlot(slot)).waitTicks(3);
    }

    private static String inv(Minecraft mc, int i, net.minecraft.world.item.Item item, int count) {
        ItemStack st = mc.player.getInventory().getItem(i);
        if (item == null) return st.isEmpty() ? null : "slot " + i + " should be empty, has " + st;
        return st.is(item) && (count < 0 || st.getCount() == count) ? null : "slot " + i + " = " + st + ", want " + item + " x" + count;
    }

    private static void resetInventory(Script s, java.util.function.Consumer<Inventory> setup) {
        s.server(server -> {
            ServerPlayer p = player(server);
            p.getInventory().clearContent();
            p.containerMenu.setCarried(ItemStack.EMPTY);
            Container grid = p.inventoryMenu.getCraftSlots();
            for (int i = 0; i < grid.getContainerSize(); i++) grid.setItem(i, ItemStack.EMPTY);
            setup.accept(p.getInventory());
            ground = p.blockPosition().below();
            ServerLevel level = server.overworld();
            for (int dx = -3; dx <= 3; dx++) {
                for (int dz = 1; dz <= 3; dz++) {
                    level.setBlock(ground.offset(dx, 0, dz), Blocks.STONE.defaultBlockState(), 3);
                    level.setBlock(ground.offset(dx, 1, dz), Blocks.AIR.defaultBlockState(), 3);
                    level.setBlock(ground.offset(dx, 2, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
            // clearing the area breaks chests left by earlier scenarios; their contents land by the player's feet
            for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(ground).inflate(16))) item.discard();
        }).waitTicks(10);
    }

    private static BlockHitResult topOf(BlockPos pos) {
        return new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false);
    }

    private static void markSelected(Script s) {
        s.run(mc -> net.minecraft.client.KeyMapping.click(((io.github.profetgit.tidypockets.mixin.KeyMappingAccessor) io.github.profetgit.tidypockets.input.Keys.PALETTE).tidypockets$key()))
            .waitTicks(3);
    }

    private static final BlockPos[] chestAt = new BlockPos[1];

    /** Share of neighbouring cell pairs (x, z and up) in the 7x3x3 test grid that hold the same block. */
    private static String sameNeighbours(Minecraft mc, double[] out) {
        int same = 0, pairs = 0, placed = 0;
        java.util.Map<Block, Integer> kinds = new java.util.HashMap<>();
        for (int layer = 1; layer <= 3; layer++) {
            for (int dz = 1; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    Block b = mc.level.getBlockState(ground.offset(dx, layer, dz)).getBlock();
                    if (b == Blocks.AIR) continue;
                    placed++;
                    kinds.merge(b, 1, Integer::sum);
                    int[][] next = {{1, 0, 0}, {0, 0, 1}, {0, 1, 0}};
                    for (int[] d : next) {
                        int x = dx + d[0], y = layer + d[1], z = dz + d[2];
                        if (x > 3 || z > 3 || y > 3) continue;
                        pairs++;
                        if (mc.level.getBlockState(ground.offset(x, y, z)).getBlock() == b) same++;
                    }
                }
            }
        }
        out[0] = pairs == 0 ? 1 : (double) same / pairs;
        out[1] = placed;
        out[2] = kinds.size();
        for (int n : kinds.values()) out[3] = Math.max(out[3], n);
        return null;
    }

    private static void clearGrid(Script s) {
        s.server(server -> {
            ServerLevel level = server.overworld();
            for (int layer = 1; layer <= 3; layer++) {
                for (int dz = 1; dz <= 3; dz++) {
                    for (int dx = -3; dx <= 3; dx++) level.setBlock(ground.offset(dx, layer, dz), Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }).waitTicks(8);
    }

    private static final StringBuilder gridLog = new StringBuilder();

    private static void placeGrid(Minecraft mc) {
        gridLog.setLength(0);
        for (int layer = 0; layer < 3; layer++) {
            for (int dz = 1; dz <= 3; dz++) {
                for (int dx = -3; dx <= 3; dx++) {
                    if (dx == 0) continue; // the player stands there
                    var r = mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(ground.offset(dx, layer, dz)));
                    if (!(r instanceof net.minecraft.world.InteractionResult.Success)) {
                        gridLog.append(" [").append(layer).append(',').append(dx).append(',').append(dz).append(' ').append(r).append(']');
                    }
                }
            }
        }
    }

    private static void palette(Script s) {
        double[] spread = new double[4], plain = new double[4];
        int[] serverSel = {-1};
        resetInventory(s, inv -> {
            inv.setItem(0, new ItemStack(Items.STONE, 64));
            inv.setItem(1, new ItemStack(Items.COBBLESTONE, 64));
            inv.setItem(2, new ItemStack(Items.DIRT, 64));
            inv.setItem(3, new ItemStack(Items.IRON_SWORD));
            inv.setItem(5, new ItemStack(Items.OAK_PLANKS, 64));
        });
        s.check("palette: which blocks are interactive", mc -> {
            Object[][] cases = {{Blocks.CHEST, true}, {Blocks.OAK_DOOR, true}, {Blocks.OAK_BUTTON, true}, {Blocks.CRAFTING_TABLE, true},
                {Blocks.LEVER, true}, {Blocks.HOPPER, true}, {Blocks.OAK_TRAPDOOR, true}, {Blocks.ENCHANTING_TABLE, true},
                {Blocks.STONE, false}, {Blocks.OAK_STAIRS, false}, {Blocks.OAK_FENCE, false}, {Blocks.OAK_LOG, false},
                {Blocks.GRASS_BLOCK, false}, {Blocks.GLASS, false}, {Blocks.OAK_LEAVES, false}, {Blocks.OAK_SLAB, false}};
            for (Object[] c : cases) {
                boolean got = io.github.profetgit.tidypockets.palette.RandomPlace.interactive(((Block) c[0]).defaultBlockState());
                if (got != (Boolean) c[1]) return c[0] + " interactive=" + got;
            }
            return null;
        });
        for (int slot : new int[] {0, 1, 2, 3}) {
            select(s, slot);
            markSelected(s);
        }
        s.check("palette: the key marks block slots", mc -> Palette.has(0) && Palette.has(1) && Palette.has(2) ? null : "marks " + Palette.slots())
            .check("palette: a sword can't join", mc -> !Palette.has(3) ? null : "sword is in the palette")
            .run(mc -> Palette.reload())
            .check("palette: marks are saved", mc -> Palette.has(0) && Palette.has(1) && Palette.has(2) && !Palette.has(3) ? null : "after reload " + Palette.slots())
            .run(mc -> mc.player.getInventory().setSelectedSlot(0))
            .waitTicks(4)
            .capture("palette-hud", 4)
            .waitTicks(6);
        select(s, 0);
        s.run(mc -> {
                TidyConfig.get().randomSpread = true;
                io.github.profetgit.tidypockets.palette.RandomPlace.rng = new java.util.Random(7)::nextDouble;
                placeGrid(mc);
            })
            .waitTicks(25)
            .run(mc -> sameNeighbours(mc, spread))
            .server(server -> serverSel[0] = player(server).getInventory().getSelectedSlot())
            .check("palette: every click placed a block", mc -> spread[1] == 54 ? null : "placed " + (int) spread[1] + " of 54, refused:" + gridLog)
            .check("palette: all three blocks show up", mc -> spread[2] == 3 && spread[3] < 40 ? null : "kinds " + (int) spread[2] + " most " + (int) spread[3])
            .check("palette: avoid-clumps keeps like blocks apart", mc -> spread[0] < 0.2 ? null : String.format("%.2f of neighbours alike", spread[0]))
            .check("palette: server holds the rolled slot", mc -> serverSel[0] == mc.player.getInventory().getSelectedSlot() ? null
                : "client " + mc.player.getInventory().getSelectedSlot() + " server " + serverSel[0])
            .check("palette: placing used the stacks", mc -> {
                int left = mc.player.getInventory().getItem(0).getCount() + mc.player.getInventory().getItem(1).getCount() + mc.player.getInventory().getItem(2).getCount();
                return left == 192 - 54 ? null : "left " + left;
            });
        clearGrid(s);
        select(s, 0);
        s.run(mc -> {
                TidyConfig.get().randomSpread = false;
                io.github.profetgit.tidypockets.palette.RandomPlace.rng = new java.util.Random(7)::nextDouble;
                placeGrid(mc);
            })
            .waitTicks(25)
            .run(mc -> sameNeighbours(mc, plain))
            .check("palette: plain random is patchier than avoid-clumps", mc -> plain[0] > spread[0] + 0.1
                ? null : String.format("plain %.2f vs spread %.2f", plain[0], spread[0]));
        clearGrid(s);
        select(s, 0);
        float[] heights = new float[6];
        boolean[] shownNow = {false};
        s.run(mc -> {
                TidyConfig.get().randomSpread = false;
                io.github.profetgit.tidypockets.palette.RandomPlace.rng = () -> 0.9;
                mc.player.setXRot(60f);
            })
            .waitTicks(8)
            .run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(ground.offset(1, 0, 2))))
            .waitTicks(2)
            .run(mc -> shownNow[0] = HandProbe.shown(mc) == mc.player.getMainHandItem());
        for (int i = 0; i < heights.length; i++) {
            int k = i;
            s.run(mc -> heights[k] = HandProbe.height(mc)).waitTicks(2);
        }
        s.check("palette: the hand shows the rolled block at once", mc -> shownNow[0] ? null : "still showing " + HandProbe.shown(mc))
            .check("palette: the hand is back up after the placing bounce", mc -> heights[3] > 0.95f ? null : "heights " + java.util.Arrays.toString(heights));
        clearGrid(s);
        select(s, 2);
        s.server(server -> {
                chestAt[0] = ground.offset(2, 1, 2);
                server.overworld().setBlock(chestAt[0], Blocks.CHEST.defaultBlockState(), 3);
            })
            .waitTicks(8)
            .run(mc -> {
                TidyConfig.get().randomSpread = true;
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(chestAt[0]));
            })
            .until("chest to open", 100, mc -> mc.gui.screen() instanceof ContainerScreen)
            .check("palette: a chest click opens it and keeps the hand", mc -> mc.player.getInventory().getSelectedSlot() == 2 ? null
                : "selected slot became " + mc.player.getInventory().getSelectedSlot())
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5)
            .server(server -> server.overworld().setBlock(chestAt[0], Blocks.AIR.defaultBlockState(), 3))
            .waitTicks(5);

        // a slot that runs out is refilled, wherever the roll came from
        resetInventory(s, inv -> {
            inv.setItem(0, new ItemStack(Items.STONE, 1));
            inv.setItem(1, new ItemStack(Items.COBBLESTONE, 1));
            inv.setItem(20, new ItemStack(Items.STONE, 40));
            inv.setItem(21, new ItemStack(Items.COBBLESTONE, 40));
        });
        s.run(mc -> {
            Palette.clear();
            mc.player.getInventory().setSelectedSlot(0);
            Palette.toggle(0, mc.player.getInventory().getItem(0));
            Palette.toggle(1, mc.player.getInventory().getItem(1));
            TidyConfig.get().randomSpread = false;
        }).waitTicks(3);
        s.run(mc -> {
                io.github.profetgit.tidypockets.palette.RandomPlace.rng = () -> 0.9;
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(ground.offset(2, 0, 2)));
            })
            .waitTicks(10)
            .check("palette: the rolled slot was refilled", mc -> {
                String a = inv(mc, 1, Items.COBBLESTONE, 40);
                return a != null ? a : inv(mc, 21, null, 0);
            })
            .check("palette: the roll left the selection on that slot", mc -> mc.player.getInventory().getSelectedSlot() == 1 ? null
                : "selected " + mc.player.getInventory().getSelectedSlot())
            .run(mc -> {
                io.github.profetgit.tidypockets.palette.RandomPlace.rng = () -> 0.1;
                mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(ground.offset(1, 0, 2)));
            })
            .waitTicks(10)
            .check("palette: refill works from the other slot too", mc -> {
                String a = inv(mc, 0, Items.STONE, 40);
                return a != null ? a : inv(mc, 20, null, 0);
            })
            .server(Scenarios::snapshotPlayer)
            .check("palette: server agrees after refills", Scenarios::serverMatches);

        // a slot that turns into a non-block leaves the palette by itself
        s.server(server -> {
                player(server).getInventory().setItem(1, new ItemStack(Items.DIAMOND_SWORD));
                player(server).getInventory().setItem(5, new ItemStack(Items.OAK_PLANKS, 64));
            })
            .waitTicks(6)
            .check("palette: a slot holding a sword drops out", mc -> !Palette.has(1) && Palette.has(0) ? null : "marks " + Palette.slots());

        // the key over a hotbar slot in the inventory screen, and Shift to clear
        s.run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)))
            .until("inventory", 100, mc -> mc.gui.screen() instanceof InventoryScreen)
            .waitTicks(5)
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                io.github.profetgit.tidypockets.screen.ScreenInput.keyPressed(scr, playerSlot(mc, 5),
                    new io.github.profetgit.tidypockets.input.KeyEvt(InputConstants.KEY_R, 0, 0));
                io.github.profetgit.tidypockets.screen.ScreenInput.keyPressed(scr, playerSlot(mc, 20),
                    new io.github.profetgit.tidypockets.input.KeyEvt(InputConstants.KEY_R, 0, 0));
            })
            .check("palette: R over a hotbar block in the inventory adds it", mc -> Palette.has(5) ? null : "marks " + Palette.slots())
            .check("palette: R over a main-inventory slot does nothing", mc -> !Palette.has(20) ? null : "slot 20 marked")
            .waitTicks(4)
            .capture("palette-inventory", 2)
            .waitTicks(4)
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                io.github.profetgit.tidypockets.Compat.forceShift = true;
                io.github.profetgit.tidypockets.screen.ScreenInput.keyPressed(scr, playerSlot(mc, 5),
                    new io.github.profetgit.tidypockets.input.KeyEvt(InputConstants.KEY_R, 0, io.github.profetgit.tidypockets.Compat.MOD_SHIFT));
                io.github.profetgit.tidypockets.Compat.forceShift = false;
            })
            .check("palette: Shift+R clears the palette", mc -> Palette.slots().isEmpty() ? null : "marks " + Palette.slots())
            .run(mc -> mc.player.closeContainer())
            .waitTicks(3)
            .run(mc -> mc.gui.setScreen(new io.github.profetgit.tidypockets.config.LegacyConfigScreen(null)))
            .waitTicks(10)
            .capture("palette-config", 2)
            .waitTicks(4)
            .run(mc -> {
                mc.gui.screen().onClose();
            })
            .waitTicks(3)
            .run(mc -> {
                io.github.profetgit.tidypockets.palette.RandomPlace.rng = null;
                TidyConfig.get().randomSpread = true;
                mc.player.closeContainer();
            })
            .waitTicks(3);
    }

    private static void refill(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(0, new ItemStack(Items.COBBLESTONE, 1));
            inv.setItem(20, new ItemStack(Items.COBBLESTONE, 40));
            inv.setItem(1, new ItemStack(Items.WATER_BUCKET));
            inv.setItem(21, new ItemStack(Items.WATER_BUCKET));
        });
        select(s, 0);
        s.check("refill setup applied", mc -> inv(mc, 0, Items.COBBLESTONE, 1));
        s.run(mc -> mc.gameMode.useItemOn(mc.player, InteractionHand.MAIN_HAND, topOf(ground.offset(0, 0, 2))))
            .waitTicks(10)
            .check("refill block", mc -> {
                String a = inv(mc, 0, Items.COBBLESTONE, 40);
                return a != null ? a : inv(mc, 20, null, 0);
            })
            .server(Scenarios::snapshotPlayer)
            .check("refill block server agrees", Scenarios::serverMatches);
        select(s, 1);
        s.run(mc -> {
                mc.player.setXRot(70f);
                mc.player.setYRot(0f);
            })
            .waitTicks(3)
            .run(mc -> mc.gameMode.useItem(mc.player, InteractionHand.MAIN_HAND))
            .waitTicks(10)
            .check("refill bucket", mc -> {
                String a = inv(mc, 1, Items.WATER_BUCKET, 1);
                return a != null ? a : inv(mc, 21, Items.BUCKET, 1);
            })
            .server(Scenarios::snapshotPlayer)
            .check("refill bucket server agrees", Scenarios::serverMatches);
    }

    private static List<ItemStack> serverPlayerView;

    private static void snapshotPlayer(MinecraftServer server) {
        Inventory inv = player(server).getInventory();
        List<ItemStack> v = new ArrayList<>();
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) v.add(inv.getItem(i).copy());
        serverPlayerView = v;
    }

    private static String serverMatches(Minecraft mc) {
        for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
            ItemStack c = mc.player.getInventory().getItem(i), sv = serverPlayerView.get(i);
            if (!ItemStack.matches(c, sv)) return "slot " + i + ": client " + c + " server " + sv;
        }
        return null;
    }

    private static ItemStack worn(net.minecraft.world.item.Item item) {
        ItemStack s = new ItemStack(item);
        io.github.profetgit.tidypockets.Compat.setDamage(s, s.getMaxDamage() - 1);
        return s;
    }

    private static void protect(Script s) {
        int[] pigId = {-1};
        resetInventory(s, inv -> {
            inv.setItem(2, worn(Items.IRON_SWORD));
            inv.setItem(22, new ItemStack(Items.IRON_SWORD));
            inv.setItem(3, worn(Items.DIAMOND_PICKAXE));
        });
        s.server(server -> {
            ServerPlayer p = player(server);
            Entity pig = net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE
                .getValue(net.minecraft.resources.Identifier.withDefaultNamespace("pig"))
                .create(server.overworld(), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            pig.snapTo(p.getX(), p.getY(), p.getZ() + 2, 0, 0);
            ((net.minecraft.world.entity.Mob) pig).setNoAi(true);
            server.overworld().addFreshEntity(pig);
            pigId[0] = pig.getId();
        }).waitTicks(20);
        select(s, 2);
        s.run(mc -> mc.gameMode.attack(mc.player, mc.level.getEntity(pigId[0])))
            .waitTicks(10)
            .check("protect swaps in a fresh sword", mc -> {
                ItemStack hand = mc.player.getInventory().getItem(2), old = mc.player.getInventory().getItem(22);
                if (!hand.is(Items.IRON_SWORD) || hand.getDamageValue() != 0) return "hand holds " + hand;
                return old.is(Items.IRON_SWORD) && old.getMaxDamage() - old.getDamageValue() == 1 ? null : "worn sword is now " + old;
            });
        select(s, 3);
        s.run(mc -> mc.gameMode.startDestroyBlock(ground.offset(1, 0, 2), Direction.UP))
            .waitTicks(10)
            .check("protect stows a worn pickaxe with no spare", mc -> {
                if (!mc.player.getInventory().getItem(3).isEmpty()) return "hand still holds " + mc.player.getInventory().getItem(3);
                for (int i = 9; i < 36; i++) {
                    ItemStack st = mc.player.getInventory().getItem(i);
                    if (st.is(Items.DIAMOND_PICKAXE)) return st.getMaxDamage() - st.getDamageValue() == 1 ? null : "pickaxe damaged to " + st;
                }
                return "pickaxe vanished";
            })
            .check("protect keeps the block intact", mc -> mc.level.getBlockState(ground.offset(1, 0, 2)).is(Blocks.STONE) ? null : "block was broken");
        s.server(server -> {
                var inv = player(server).getInventory();
                for (int i = 0; i < 36; i++) {
                    if (inv.getItem(i).is(Items.DIAMOND_PICKAXE)) {
                        ItemStack st = inv.getItem(i);
                        inv.setItem(i, ItemStack.EMPTY);
                        inv.setItem(3, st);
                        break;
                    }
                }
            }).waitTicks(5)
            .run(mc -> mc.gameMode.startDestroyBlock(ground.offset(1, 0, 2), Direction.UP))
            .waitTicks(10)
            .check("protect lets a deliberately re-equipped tool be used", mc -> {
                ItemStack st = mc.player.getInventory().getItem(3);
                return st.is(Items.DIAMOND_PICKAXE) && st.getMaxDamage() - st.getDamageValue() == 1 ? null : "hand holds " + st;
            });
        resetInventory(s, inv -> {
            for (int i = 9; i < 36; i++) inv.setItem(i, new ItemStack(Items.DIRT, 64));
            inv.setItem(4, worn(Items.DIAMOND_PICKAXE));
        });
        select(s, 4);
        s.run(mc -> mc.gameMode.startDestroyBlock(ground.offset(-1, 0, 2), Direction.UP))
            .waitTicks(10)
            .check("protect blocks the action when the inventory is full", mc -> {
                ItemStack st = mc.player.getInventory().getItem(4);
                return st.is(Items.DIAMOND_PICKAXE) && st.getMaxDamage() - st.getDamageValue() == 1 ? null : "hand holds " + st;
            });
    }

    /** Animations slowed 20x, so a screenshot a few ticks in is still inside the effect. */
    private static final double SLOW = 0.05;

    private static final class Grab {
        byte[] rgba;
        int width;
        double scale;

        /** The pixels of a 16x16 GUI slot, as RGB triples. */
        int[] slot(int guiX, int guiY) {
            int x0 = (int) Math.round(guiX * scale), y0 = (int) Math.round(guiY * scale), n = (int) Math.round(16 * scale);
            int[] out = new int[n * n * 3];
            for (int y = 0; y < n; y++) {
                for (int x = 0; x < n; x++) {
                    int o = ((y0 + y) * width + x0 + x) * 4;
                    for (int c = 0; c < 3; c++) out[(y * n + x) * 3 + c] = rgba[o + c] & 255;
                }
            }
            return out;
        }
    }

    private static void grab(Script s, String name, Grab into) {
        s.run(mc -> {
                into.rgba = null;
                Screenshot.takeScreenshot(io.github.profetgit.tidypockets.Compat.mainTarget(mc), (com.mojang.blaze3d.platform.NativeImage img) -> {
                    try (img) {
                        java.nio.ByteBuffer src = io.github.profetgit.tidypockets.Compat.pixelBytes(img);
                        byte[] b = new byte[img.getWidth() * img.getHeight() * 4];
                        src.get(0, b);
                        into.width = img.getWidth();
                        into.scale = img.getWidth() / (double) mc.getWindow().getGuiScaledWidth();
                        into.rgba = b;
                    }
                });
            })
            .capture(name, 1)
            .until("screenshot " + name, 100, mc -> into.rgba != null);
    }

    /** Share of pixels that differ visibly between two slot grabs. */
    private static double differing(int[] a, int[] b) {
        int n = 0;
        for (int i = 0; i < a.length; i += 3) {
            if (Math.abs(a[i] - b[i]) + Math.abs(a[i + 1] - b[i + 1]) + Math.abs(a[i + 2] - b[i + 2]) > 24) n++;
        }
        return n / (a.length / 3.0);
    }

    /** Mean red-over-green of a slot grab. */
    private static double redness(int[] a) {
        double n = 0;
        for (int i = 0; i < a.length; i += 3) n += a[i] - a[i + 1];
        return n / (a.length / 3.0);
    }

    private static int[] screenPos(Minecraft mc, Slot slot) {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) mc.gui.screen();
        return new int[] {a.tidypockets$left() + slot.x, a.tidypockets$top() + slot.y};
    }

    /** A stack shift-clicked onto a partial stack: the target keeps its old stack on screen while the new one flies in. */
    private static void mergeFlight(Script s) {
        resetInventory(s, inv -> inv.setItem(8, new ItemStack(Items.APPLE, 20)));
        s.run(mc -> TidyConfig.get().animSpeed = SLOW);
        openChest(s, new BlockPos(-2, 0, 0), c -> c.setItem(0, new ItemStack(Items.APPLE, 10)));
        watchMerge(s, "merge", mc -> chestSlots(mc).get(0), mc -> chestSlots(mc).get(1), mc -> {
            AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
            io.github.profetgit.tidypockets.input.MouseEvt e = at(mc, playerSlot(mc, 8), LEFT, io.github.profetgit.tidypockets.Compat.MOD_SHIFT);
            io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
            io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
        }, 30);
    }

    /** The same through the creative item grid, which tops up a partial hotbar stack. */
    private static void creativeMergeFlight(Script s) {
        ItemStack[] item = new ItemStack[1];
        resetInventory(s, inv -> {});
        openCreative(s, CreativeModeTab.Type.CATEGORY);
        s.run(mc -> item[0] = creativeMenu(mc).get(0).getItem().copy())
            .run(mc -> mc.player.closeContainer())
            .server(server -> player(server).getInventory().setItem(1, item[0].copyWithCount(10)))
            .waitTicks(5)
            .run(mc -> TidyConfig.get().animSpeed = SLOW);
        openCreative(s, CreativeModeTab.Type.CATEGORY);
        watchMerge(s, "creative-merge", mc -> playerSlot(mc, 1), mc -> playerSlot(mc, 2),
            mc -> Creative.grab((AbstractContainerScreen<?>) mc.gui.screen(), creativeMenu(mc).get(0)), 64);
    }

    /** Screenshots the target slot before, during and after a flight onto the stack it already holds, then closes the screen. */
    private static void watchMerge(Script s, String name, java.util.function.Function<Minecraft, Slot> target,
            java.util.function.Function<Minecraft, Slot> empty, java.util.function.Consumer<Minecraft> move, int count) {
        Grab before = new Grab(), flying = new Grab(), landed = new Grab();
        int[][] at = new int[2][];
        boolean[] inFlight = new boolean[1];
        // the pointer stays off the slots under test, so no hover highlight; the screen's own pop plays out first
        s.run(mc -> mc.mouseHandler.releaseMouse())
            .waitTicks(100)
            .run(mc -> {
                at[0] = screenPos(mc, target.apply(mc));
                at[1] = screenPos(mc, empty.apply(mc));
            });
        grab(s, name + "-0-before", before);
        s.run(move::accept)
            .waitTicks(5)
            .run(mc -> inFlight[0] = io.github.profetgit.tidypockets.anim.FlyAnims.under(target.apply(mc)) != null);
        grab(s, name + "-1-flying", flying);
        s.check(name + " flight: the stack is still on its way when looked at", mc -> inFlight[0]
                && target.apply(mc).getItem().getCount() == count ? null : "in flight " + inFlight[0] + ", target " + target.apply(mc).getItem())
            .check(name + " flight: the occupied target slot is not blanked", mc -> {
                int[] now = flying.slot(at[0][0], at[0][1]);
                double blank = differing(now, flying.slot(at[1][0], at[1][1])), old = differing(now, before.slot(at[0][0], at[0][1]));
                return blank > 0.1 && old < 0.02 ? null : String.format("differs from an empty slot %.3f, from the old stack %.3f", blank, old);
            })
            .waitTicks(50);
        grab(s, name + "-2-landed", landed);
        s.check(name + " flight: the new count shows after landing", mc -> {
                int[] now = landed.slot(at[0][0], at[0][1]);
                double blank = differing(now, landed.slot(at[1][0], at[1][1])), old = differing(now, before.slot(at[0][0], at[0][1]));
                return blank > 0.1 && old > 0.005 ? null : String.format("differs from an empty slot %.3f, from the old stack %.3f", blank, old);
            })
            .run(mc -> {
                TidyConfig.get().animSpeed = 1.0;
                mc.player.closeContainer();
            })
            .waitTicks(5);
    }

    /** Tool protection empties the held slot: the red shake belongs to that slot and no other. */
    private static void stowShake(Script s) {
        stowShake(s, "shake-first-empty", Items.STONE_PICKAXE, new int[] {0, 1, 2});
        stowShake(s, "shake-later-empty", Items.IRON_PICKAXE, new int[] {1, 2});
    }

    private static void stowShake(Script s, String name, net.minecraft.world.item.Item tool, int[] filled) {
        Grab before = new Grab(), during = new Grab();
        resetInventory(s, inv -> {
            for (int i : filled) inv.setItem(i, new ItemStack(Items.DIRT, 5));
            inv.setItem(3, worn(tool));
        });
        select(s, 3);
        s.run(mc -> TidyConfig.get().animSpeed = SLOW).waitTicks(60);
        grab(s, name + "-0-before", before);
        s.run(mc -> mc.gameMode.startDestroyBlock(ground.offset(1, 0, 2), Direction.UP)).waitTicks(5);
        grab(s, name + "-1-shaking", during);
        s.check(name + ": only the stowed slot washes red", mc -> {
                if (!mc.player.getInventory().getItem(3).isEmpty()) return "hand still holds " + mc.player.getInventory().getItem(3);
                int w = mc.getWindow().getGuiScaledWidth(), y = mc.getWindow().getGuiScaledHeight() - 19;
                List<Integer> red = new ArrayList<>();
                StringBuilder log = new StringBuilder();
                for (int i = 0; i < 9; i++) {
                    if (!mc.player.getInventory().getItem(i).isEmpty()) continue;
                    int x = w / 2 - 88 + i * 20;
                    double d = redness(during.slot(x, y)) - redness(before.slot(x, y));
                    // the slot the tool left looked different before, so its baseline is an empty neighbour
                    if (i == 3) d = redness(during.slot(x, y)) - redness(before.slot(w / 2 - 88 + 4 * 20, y));
                    log.append(String.format(" %d:%+.0f", i, d));
                    if (d > 20) red.add(i);
                }
                return red.equals(List.of(3)) ? null : "red slots " + red + ", redness change" + log;
            })
            .run(mc -> TidyConfig.get().animSpeed = 1.0)
            .waitTicks(10);
    }

    private static void openChest(Script s, BlockPos offset, java.util.function.Consumer<Container> setup) {
        s.server(server -> {
                ServerPlayer p = player(server);
                ServerLevel level = server.overworld();
                BlockPos at = p.blockPosition().offset(offset);
                level.setBlock(at, Blocks.CHEST.defaultBlockState(), 3);
                BlockState st = level.getBlockState(at);
                Container c = ChestBlock.getContainer((ChestBlock) st.getBlock(), st, level, at, true);
                for (int i = 0; i < c.getContainerSize(); i++) c.setItem(i, ItemStack.EMPTY);
                setup.accept(c);
                p.openMenu(st.getMenuProvider(level, at));
            })
            .until("chest screen", 200, mc -> mc.gui.screen() instanceof ContainerScreen && !chestSlots(mc).isEmpty())
            .waitTicks(8);
    }

    private static Slot playerSlot(Minecraft mc, int invIndex) {
        for (Slot sl : mc.player.containerMenu.slots) {
            if (sl.container == mc.player.getInventory() && Inv.index(sl) == invIndex) return sl;
        }
        throw new IllegalStateException("no slot for inventory index " + invIndex);
    }

    private static void scroll(Minecraft mc, Slot slot, double amount, boolean shift) {
        AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) scr;
        io.github.profetgit.tidypockets.Compat.forceShift = shift;
        io.github.profetgit.tidypockets.Compat.mouseScrolled(scr, a.tidypockets$left() + slot.x + 8, a.tidypockets$top() + slot.y + 8, 0, amount);
        io.github.profetgit.tidypockets.Compat.forceShift = false;
    }

    private static io.github.profetgit.tidypockets.input.MouseEvt at(Minecraft mc, Slot slot, int button, int mods) {
        AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) mc.gui.screen();
        return new io.github.profetgit.tidypockets.input.MouseEvt(a.tidypockets$left() + slot.x + 8, a.tidypockets$top() + slot.y + 8, button, mods);
    }

    private static String dump(Minecraft mc) {
        StringBuilder b = new StringBuilder("chest[");
        for (Slot sl : chestSlots(mc)) if (sl.hasItem()) b.append(sl.getContainerSlot()).append('=').append(sl.getItem()).append(' ');
        b.append("] player[");
        for (int i = 0; i < 36; i++) if (!mc.player.getInventory().getItem(i).isEmpty()) b.append(i).append('=').append(mc.player.getInventory().getItem(i)).append(' ');
        return b.append("] cursor=").append(mc.player.containerMenu.getCarried()).toString();
    }

    private static int count(List<Slot> slots, net.minecraft.world.item.Item item) {
        int n = 0;
        for (Slot sl : slots) if (sl.getItem().is(item)) n += sl.getItem().getCount();
        return n;
    }

    private static void mouse(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(10, new ItemStack(Items.STONE, 20));
            inv.setItem(11, new ItemStack(Items.OAK_LOG, 5));
            inv.setItem(12, new ItemStack(Items.TORCH, 7));
            inv.setItem(13, new ItemStack(Items.BREAD, 3));
        });
        openChest(s, new BlockPos(-2, 0, 0), c -> {
            c.setItem(0, new ItemStack(Items.DIRT, 10));
            c.setItem(1, new ItemStack(Items.DIRT, 10));
            c.setItem(2, new ItemStack(Items.DIRT, 10));
        });
        s.capture("fly-wheel", 12)
            .run(mc -> scroll(mc, playerSlot(mc, 10), -1, false))
            .waitTicks(4)
            .check("wheel down moves one item", mc -> count(chestSlots(mc), Items.STONE) == 1
                && mc.player.getInventory().getItem(10).getCount() == 19 ? null : dump(mc))
            .run(mc -> scroll(mc, playerSlot(mc, 10), 1, false))
            .waitTicks(4)
            .check("wheel up pulls it back", mc -> count(chestSlots(mc), Items.STONE) == 0
                && mc.player.getInventory().getItem(10).getCount() == 20 ? null : dump(mc))
            .run(mc -> scroll(mc, playerSlot(mc, 10), -1, true))
            .waitTicks(4)
            .check("shift+wheel moves the stack", mc -> count(chestSlots(mc), Items.STONE) == 20 ? null : dump(mc))
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                int shift = io.github.profetgit.tidypockets.Compat.MOD_SHIFT;
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, at(mc, playerSlot(mc, 11), LEFT, shift), false);
                io.github.profetgit.tidypockets.Compat.mouseDragged(scr, at(mc, playerSlot(mc, 12), LEFT, shift), 0, 0);
                io.github.profetgit.tidypockets.Compat.mouseDragged(scr, at(mc, playerSlot(mc, 13), LEFT, shift), 0, 0);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, at(mc, playerSlot(mc, 13), LEFT, shift));
            })
            .waitTicks(4)
            .check("shift-drag moves every slot passed", mc -> count(chestSlots(mc), Items.OAK_LOG) == 5
                && count(chestSlots(mc), Items.TORCH) == 7 && count(chestSlots(mc), Items.BREAD) == 3 ? null
                : dump(mc))
            .run(mc -> click(mc, chestSlots(mc).get(0), LEFT))
            .waitTicks(4)
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                List<Slot> c = chestSlots(mc);
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, at(mc, c.get(1), LEFT, 0), false);
                io.github.profetgit.tidypockets.Compat.mouseDragged(scr, at(mc, c.get(2), LEFT, 0), 0, 0);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, at(mc, c.get(2), LEFT, 0));
            })
            .waitTicks(4)
            .check("drag collects matching stacks onto the cursor", mc -> {
                ItemStack carried = mc.player.containerMenu.getCarried();
                return carried.is(Items.DIRT) && carried.getCount() == 30 && count(chestSlots(mc), Items.DIRT) == 0 ? null
                    : "cursor " + carried + ", chest dirt " + count(chestSlots(mc), Items.DIRT);
            })
            .run(mc -> click(mc, chestSlots(mc).get(0), LEFT))
            .waitTicks(4)
            .check("mouse moves keep server in sync", mc -> {
                List<Slot> c = chestSlots(mc);
                return c.get(0).getItem().is(Items.DIRT) && c.get(0).getItem().getCount() == 30 ? null : "slot 0 = " + c.get(0).getItem();
            })
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5);
    }

    private static void pressButton(Minecraft mc, String name) {
        AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
        for (var child : scr.children()) {
            if (child instanceof net.minecraft.client.gui.components.ImageButton b
                && b.getMessage().getContents() instanceof net.minecraft.network.chat.contents.TranslatableContents t
                && t.getKey().equals("tidypockets.button." + name)) {
                io.github.profetgit.tidypockets.input.MouseEvt e = new io.github.profetgit.tidypockets.input.MouseEvt(b.getX() + 5, b.getY() + 5, LEFT, 0);
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
                return;
            }
        }
        throw new IllegalStateException("no " + name + " button on " + scr.getClass().getSimpleName());
    }

    private static void tools(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(10, new ItemStack(Items.STONE, 20));
            inv.setItem(11, new ItemStack(Items.DIRT, 5));
            inv.setItem(12, new ItemStack(Items.TORCH, 10));
            inv.setItem(13, new ItemStack(Items.BREAD, 3));
            inv.setItem(14, new ItemStack(Items.APPLE, 4));
            inv.setItem(0, new ItemStack(Items.STONE, 30));
            inv.setItem(1, new ItemStack(Items.TORCH, 10));
        });
        openChest(s, new BlockPos(-2, 0, -2), c -> {
            c.setItem(0, new ItemStack(Items.STONE, 1));
            c.setItem(1, new ItemStack(Items.DIRT, 1));
            c.setItem(6, new ItemStack(Items.TORCH, 64));
        });
        s.capture("buttons", 3)
            .waitTicks(2)
            .run(mc -> pressButton(mc, "deposit"))
            .waitTicks(5)
            .check("deposit moves matching main-inventory stacks", mc -> {
                Inventory inv = mc.player.getInventory();
                if (!inv.getItem(10).isEmpty() || !inv.getItem(11).isEmpty() || !inv.getItem(12).isEmpty()) return dump(mc);
                if (inv.getItem(13).getCount() != 3) return "bread moved: " + dump(mc);
                if (inv.getItem(14).getCount() != 4) return "apple moved: " + dump(mc);
                return inv.getItem(0).getCount() == 30 && inv.getItem(1).getCount() == 10 ? null : "hotbar touched: " + dump(mc);
            })
            .run(mc -> pressButton(mc, "restock"))
            .waitTicks(5)
            .check("restock tops up partial stacks", mc -> {
                Inventory inv = mc.player.getInventory();
                return inv.getItem(0).getCount() == 51 && inv.getItem(1).getCount() == 64 && inv.getItem(13).getCount() == 3
                    ? null : dump(mc);
            })
            .check("tools keep items conserved", mc -> count(chestSlots(mc), Items.TORCH) + mc.player.getInventory().getItem(1).getCount() == 84
                ? null : dump(mc))
            .run(mc -> {
                SlotLocks.toggle(13, mc.player.getInventory().getItem(13));
                io.github.profetgit.tidypockets.Compat.forceShift = true;
                pressButton(mc, "deposit");
            })
            .waitTicks(5)
            .check("shift deposit moves every unlocked main stack", mc -> {
                Inventory inv = mc.player.getInventory();
                for (int i = 9; i < 36; i++) if (i != 13 && !inv.getItem(i).isEmpty()) return "slot " + i + ": " + dump(mc);
                if (inv.getItem(13).getCount() != 3) return "locked bread moved: " + dump(mc);
                if (inv.getItem(0).getCount() != 51 || inv.getItem(1).getCount() != 64) return "hotbar touched: " + dump(mc);
                return count(chestSlots(mc), Items.APPLE) == 4 ? null : "apple missing from chest";
            })
            .run(mc -> pressButton(mc, "restock"))
            .waitTicks(5)
            .check("shift restock takes everything", mc -> {
                for (Slot c : chestSlots(mc)) if (c.hasItem()) return "left in chest: " + c.getItem();
                Inventory inv = mc.player.getInventory();
                int stone = 0, torch = 0, apple = 0;
                for (int i = 0; i < 36; i++) {
                    ItemStack it = inv.getItem(i);
                    if (it.is(Items.STONE)) stone += it.getCount();
                    if (it.is(Items.TORCH)) torch += it.getCount();
                    if (it.is(Items.APPLE)) apple += it.getCount();
                }
                return stone == 51 && torch == 84 && apple == 4 ? null : stone + "/" + torch + "/" + apple + " " + dump(mc);
            })
            .run(mc -> {
                io.github.profetgit.tidypockets.Compat.forceShift = false;
                SlotLocks.toggle(13, ItemStack.EMPTY);
            })
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                io.github.profetgit.tidypockets.Compat.keyPressed(scr, new io.github.profetgit.tidypockets.input.KeyEvt(InputConstants.KEY_F, 0,
                    // the left Ctrl bit alone, as a keyboard sends it
                    io.github.profetgit.tidypockets.Compat.MOD_CONTROL & -io.github.profetgit.tidypockets.Compat.MOD_CONTROL));
                if (scr.getFocused() instanceof net.minecraft.client.gui.components.EditBox box) box.setValue("torch");
            })
            .waitTicks(3)
            .capture("search", 3)
            .waitTicks(3)
            .check("ctrl+f opens search", mc -> "torch".equals(io.github.profetgit.tidypockets.tools.ContainerTools.query(
                (AbstractContainerScreen<?>) mc.gui.screen())) ? null : "search query not set")
            .run(mc -> io.github.profetgit.tidypockets.Compat.keyPressed(((AbstractContainerScreen<?>) mc.gui.screen()), 
                new io.github.profetgit.tidypockets.input.KeyEvt(InputConstants.KEY_E, 0, 0)))
            .waitTicks(2)
            .check("typing in search does not close the screen", mc -> mc.gui.screen() instanceof ContainerScreen ? null : "screen closed")
            .run(mc -> {
                pressButton(mc, "search");
                pressButton(mc, "search");
            })
            .waitTicks(2)
            .check("search button leaves the box focused", mc -> mc.gui.screen().getFocused() instanceof net.minecraft.client.gui.components.EditBox
                ? null : "focus on " + mc.gui.screen().getFocused())
            //? if >=1.21.9 {
            .check("shift and ctrl bits read as vanilla reads them", mc -> {
                for (int bit = 1; bit < 1 << 16; bit <<= 1) {
                    var ours = new io.github.profetgit.tidypockets.input.KeyEvt(0, 0, bit);
                    var mouse = new io.github.profetgit.tidypockets.input.MouseEvt(0, 0, 0, bit);
                    //? if >=26.4 {
                    /*var theirs = new net.minecraft.client.input.KeyEvent(0, 0, bit, false);
                    *///?} else {
                    var theirs = new net.minecraft.client.input.KeyEvent(0, 0, bit);
                    //?}
                    if (ours.hasShiftDown() != theirs.hasShiftDown() || mouse.hasShiftDown() != theirs.hasShiftDown()) return "shift, bit " + bit;
                    if (ours.hasControlDown() != theirs.hasControlDown() || mouse.hasControlDown() != theirs.hasControlDown()) return "ctrl, bit " + bit;
                }
                return null;
            })
            //?}
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5);
    }

    private static double[] amounts = new double[2];

    private static net.minecraft.client.gui.components.AbstractScrollArea scrollArea(Minecraft mc) {
        for (var c : mc.gui.screen().children()) {
            if (c instanceof net.minecraft.client.gui.components.AbstractScrollArea a) return a;
        }
        throw new IllegalStateException("no scroll area");
    }

    private static void anims(Script s) {
        resetInventory(s, inv -> {
            for (int i = 0; i < 9; i++) inv.setItem(i, new ItemStack(Items.STONE, i + 1));
            inv.setItem(20, new ItemStack(Items.DIAMOND_HELMET));
        });
        int[] blurs = new int[1];
        s.run(mc -> blurs[0] = io.github.profetgit.tidypockets.anim.Blur.drawn)
            .capture("pop-chest", 16);
        openChest(s, new BlockPos(2, 0, 2), c -> {
            c.setItem(3, new ItemStack(Items.TORCH, 12));
            c.setItem(13, new ItemStack(Items.BREAD, 5));
        });
        s.check("blur: the world behind a chest is blurred",
                mc -> io.github.profetgit.tidypockets.anim.Blur.drawn > blurs[0] ? null : "no blur was drawn")
            .check("pop: the game's and mods' own shaders don't switch the pop off",
                mc -> io.github.profetgit.tidypockets.config.Conflicts.guiShaders ? "read as a resource pack's" : null)
            .run(mc -> mc.player.closeContainer()).waitTicks(5);
        select(s, 0);
        s.capture("hotbar-glide", 10)
            .run(mc -> mc.player.getInventory().setSelectedSlot(6))
            .waitTicks(8)
            .capture("inventory-pop", 14)
            .run(mc -> mc.gui.setScreen(new InventoryScreen(mc.player)))
            .waitTicks(20)
            .capture("player-hop", 16)
            .server(server -> {
                Inventory inv = player(server).getInventory();
                player(server).setItemSlot(net.minecraft.world.entity.EquipmentSlot.HEAD, inv.getItem(20).copy());
                inv.setItem(20, ItemStack.EMPTY);
            })
            .waitTicks(20)
            .check("equipping with the inventory open keeps working", mc -> mc.player.getItemBySlot(
                net.minecraft.world.entity.EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET) ? null : "helmet not equipped")
            .run(mc -> {
                mc.player.closeContainer();
                mc.gui.setScreen(new io.github.profetgit.tidypockets.config.LegacyConfigScreen(null));
            })
            .waitTicks(10)
            .capture("config", 2)
            .waitTicks(3)
            .check("config screen opens", mc -> mc.gui.screen() instanceof io.github.profetgit.tidypockets.config.LegacyConfigScreen ? null
                : "screen is " + mc.gui.screen())
            .capture("smooth-scroll", 14)
            .run(mc -> {
                var area = scrollArea(mc);
                //? if >=1.20.2 {
                io.github.profetgit.tidypockets.Compat.mouseScrolled(area, area.getX() + 10, area.getY() + 10, 0, -3);
                //?} else {
                /*io.github.profetgit.tidypockets.Compat.mouseScrolled(area, 10, 10, 0, -3);
                *///?}
            })
            .waitTicks(1)
            .run(mc -> amounts[0] = scrollArea(mc).scrollAmount())
            .waitTicks(10)
            .run(mc -> amounts[1] = scrollArea(mc).scrollAmount())
            .check("list scrolls smoothly", mc -> amounts[1] > 0 && amounts[0] < amounts[1] ? null
                : "scroll amounts " + amounts[0] + " then " + amounts[1])
            .run(mc -> mc.gui.setScreen(null))
            .waitTicks(5);
    }

    /** 3D pictures (enchanting book, smithing armour stand) are drawn outside the GUI pose but must pop with the panel. */
    private static void pictures(Script s) {
        picturePop(s, "pop-enchanting", Blocks.ENCHANTING_TABLE, EnchantmentScreen.class, new BlockPos(2, 0, -2));
        picturePop(s, "pop-smithing", Blocks.SMITHING_TABLE, SmithingScreen.class, new BlockPos(-2, 0, -2));
    }

    private static void picturePop(Script s, String name, Block block, Class<?> screen, BlockPos offset) {
        int[] posed = new int[2];
        s.run(mc -> io.github.profetgit.tidypockets.anim.ScreenPop.posedPictures = 0)
            .capture(name, 30)
            .server(server -> {
                ServerPlayer p = player(server);
                ServerLevel level = server.overworld();
                BlockPos at = p.blockPosition().offset(offset);
                level.setBlock(at, block.defaultBlockState(), 3);
                p.openMenu(level.getBlockState(at).getMenuProvider(level, at));
            })
            .until(name + " screen", 200, mc -> screen.isInstance(mc.gui.screen()))
            .waitTicks(8)
            .run(mc -> posed[0] = io.github.profetgit.tidypockets.anim.ScreenPop.posedPictures)
            .waitTicks(10)
            .run(mc -> posed[1] = io.github.profetgit.tidypockets.anim.ScreenPop.posedPictures)
            .check(name + ": the 3D picture pops with the panel", mc -> posed[0] > 0 || !io.github.profetgit.tidypockets.Compat.HAS_PIP ? null : "no picture took the pop pose")
            .check(name + ": after the pop the picture keeps vanilla's pose", mc -> posed[1] == posed[0] ? null
                : (posed[1] - posed[0]) + " pictures posed after the pop ended")
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5);
    }

    private static void locks(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(0, new ItemStack(Items.DIAMOND_SWORD));
            inv.setItem(12, new ItemStack(Items.DIRT, 32));
            inv.setItem(13, new ItemStack(Items.DIRT, 5));
            inv.setItem(14, new ItemStack(Items.BREAD, 4));
        });
        s.run(mc -> {
                SlotLocks.toggle(0, mc.player.getInventory().getItem(0));
                SlotLocks.toggle(12, mc.player.getInventory().getItem(12));
                SlotLocks.toggle(14, mc.player.getInventory().getItem(14));
                mc.gui.setScreen(new InventoryScreen(mc.player));
            })
            .until("inventory", 100, mc -> mc.gui.screen() instanceof InventoryScreen)
            .waitTicks(5)
            .run(mc -> click(mc, playerSlot(mc, 12), LEFT))
            .waitTicks(3)
            .check("lock: clicking a locked stack doesn't pick it up", mc -> mc.player.containerMenu.getCarried().isEmpty()
                && mc.player.getInventory().getItem(12).getCount() == 32 ? null : "cursor " + mc.player.containerMenu.getCarried())
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                io.github.profetgit.tidypockets.input.MouseEvt e = at(mc, playerSlot(mc, 0), LEFT, io.github.profetgit.tidypockets.Compat.MOD_SHIFT);
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
            })
            .waitTicks(3)
            .check("lock: shift-click leaves a locked item in place", mc -> mc.player.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
                ? null : "hotbar 0 = " + mc.player.getInventory().getItem(0))
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                int shift = io.github.profetgit.tidypockets.Compat.MOD_SHIFT;
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, at(mc, playerSlot(mc, 15), LEFT, shift), false);
                io.github.profetgit.tidypockets.Compat.mouseDragged(scr, at(mc, playerSlot(mc, 14), LEFT, shift), 0, 0);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, at(mc, playerSlot(mc, 14), LEFT, shift));
            })
            .waitTicks(3)
            .check("lock: shift-drag skips a locked item", mc -> mc.player.getInventory().getItem(14).is(Items.BREAD)
                ? null : "slot 14 = " + mc.player.getInventory().getItem(14))
            .run(mc -> click(mc, playerSlot(mc, 13), LEFT))
            .waitTicks(2)
            .run(mc -> click(mc, playerSlot(mc, 12), LEFT))
            .waitTicks(3)
            .check("lock: matching items can still be added", mc -> mc.player.getInventory().getItem(12).getCount() == 37
                && mc.player.containerMenu.getCarried().isEmpty() ? null : "slot 12 = " + mc.player.getInventory().getItem(12))
            .run(mc -> mc.player.closeContainer())
            .waitTicks(3);
        select(s, 0);
        s.run(mc -> io.github.profetgit.tidypockets.Compat.dropHeld())
            .waitTicks(5)
            .check("lock: Q doesn't drop a locked item", mc -> mc.player.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
                ? null : "hotbar 0 = " + mc.player.getInventory().getItem(0))
            .server(server -> {
                Inventory inv = player(server).getInventory();
                inv.setItem(12, ItemStack.EMPTY);
                inv.setItem(0, ItemStack.EMPTY);
            })
            .waitTicks(25)
            .check("lock: a lock goes away with its item", mc -> !SlotLocks.isLocked(12) ? null : "slot 12 still locked")
            .check("lock: a hotbar lock keeps its remembered item", mc -> SlotLocks.isLocked(0) ? null : "hotbar 0 unlocked")
            .run(mc -> {
                SlotLocks.toggle(0, ItemStack.EMPTY);
                if (SlotLocks.isLocked(14)) SlotLocks.toggle(14, ItemStack.EMPTY);
            })
            .waitTicks(3);
    }

    private static void creative(Script s) {
        s.server(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode creative @a"))
            .waitTicks(10)
            .run(mc -> mc.gui.setScreen(new net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen(
                mc.player, mc.player.connection.enabledFeatures(), false)))
            .waitTicks(20)
            .capture("creative-scroll", 14)
            .run(mc -> io.github.profetgit.tidypockets.Compat.mouseScrolled(mc.gui.screen(), 213, 100, 0, -1))
            .waitTicks(10)
            .check("creative screen scrolls", mc -> mc.gui.screen() instanceof net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen
                ? null : "screen closed")
            .run(mc -> mc.player.closeContainer())
            .waitTicks(5);
        creativeInventoryTab(s);
        creativeItemTabs(s);
        creativeMergeFlight(s);
        s.server(server -> server.getCommands().performPrefixedCommand(server.createCommandSourceStack(), "gamemode survival @a"))
            .waitTicks(5);
    }

    private static void openCreative(Script s, CreativeModeTab.Type type) {
        s.run(mc -> mc.gui.setScreen(new CreativeModeInventoryScreen(mc.player, mc.player.connection.enabledFeatures(), false)))
            .until("creative screen", 100, mc -> mc.gui.screen() instanceof CreativeModeInventoryScreen)
            .waitTicks(5)
            .run(mc -> {
                CreativeModeTab tab = type == CreativeModeTab.Type.CATEGORY ? CreativeModeTabs.getDefaultTab()
                    : CreativeModeTabs.allTabs().stream().filter(t -> t.getType() == type).findFirst().orElseThrow();
                ((CreativeScreenInvoker) mc.gui.screen()).tidypockets$selectTab(tab);
            })
            .waitTicks(10);
    }

    private static List<Slot> creativeMenu(Minecraft mc) {
        return ((AbstractContainerScreen<?>) mc.gui.screen()).getMenu().slots;
    }

    private static void shiftDrag(Minecraft mc, Slot... path) {
        AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
        int shift = io.github.profetgit.tidypockets.Compat.MOD_SHIFT;
        io.github.profetgit.tidypockets.Compat.mouseClicked(scr, at(mc, path[0], LEFT, shift), false);
        for (int i = 1; i < path.length; i++) io.github.profetgit.tidypockets.Compat.mouseDragged(scr, at(mc, path[i], LEFT, shift), 0, 0);
        io.github.profetgit.tidypockets.Compat.mouseReleased(scr, at(mc, path[path.length - 1], LEFT, shift));
    }

    /** The "Survival Inventory" tab works like the survival inventory; the trash can spares locked slots. */
    private static void creativeInventoryTab(Script s) {
        resetInventory(s, inv -> {
            inv.setItem(9, new ItemStack(Items.STONE, 20));
            inv.setItem(10, new ItemStack(Items.OAK_LOG, 5));
            inv.setItem(11, new ItemStack(Items.TORCH, 7));
            inv.setItem(12, new ItemStack(Items.BREAD, 3));
            inv.setItem(20, new ItemStack(Items.DIRT, 32));
            inv.setItem(25, new ItemStack(Items.COBBLESTONE, 10));
            inv.setItem(33, new ItemStack(Items.COBBLESTONE, 5));
        });
        openCreative(s, CreativeModeTab.Type.INVENTORY);
        s.check("creative inv: the inventory tab is open", mc -> Creative.tab(mc.gui.screen()) == Creative.Tab.INVENTORY ? null : "tab " + Creative.tab(mc.gui.screen()))
            .run(mc -> shiftDrag(mc, playerSlot(mc, 10), playerSlot(mc, 11), playerSlot(mc, 12)))
            .waitTicks(4)
            .check("creative inv: shift-drag moves every slot passed", mc -> count(hotbar(mc), Items.OAK_LOG) == 5
                && count(hotbar(mc), Items.TORCH) == 7 && count(hotbar(mc), Items.BREAD) == 3 && mc.player.getInventory().getItem(11).isEmpty()
                ? null : "hotbar " + hotbar(mc).stream().map(Slot::getItem).toList())
            .run(mc -> scroll(mc, playerSlot(mc, 9), -1, false))
            .waitTicks(4)
            .check("creative inv: wheel moves one item to the hotbar", mc -> count(hotbar(mc), Items.STONE) == 1
                && mc.player.getInventory().getItem(9).getCount() == 19 ? null : "slot 9 = " + mc.player.getInventory().getItem(9))
            .run(mc -> click(mc, playerSlot(mc, 35), MIDDLE))
            .waitTicks(4)
            .check("creative inv: middle-click sorts", mc -> {
                List<Slot> main = mainSlots(mc);
                boolean[] locked = new boolean[main.size()];
                for (int i = 0; i < locked.length; i++) locked[i] = SlotLocks.isLocked(Inv.index(main.get(i)));
                return count(main, Items.COBBLESTONE) == 15 && ClickPlanner.plan(StackKeys.read(main), locked).clicks().isEmpty()
                    ? null : "main not sorted: " + main.stream().map(Slot::getItem).filter(i -> !i.isEmpty()).toList();
            })
            .server(server -> player(server).getInventory().setItem(34, new ItemStack(Items.COBBLESTONE, 7)))
            .waitTicks(5)
            .run(mc -> {
                AbstractContainerScreenAccessor a = (AbstractContainerScreenAccessor) mc.gui.screen();
                io.github.profetgit.tidypockets.input.MouseEvt e = new io.github.profetgit.tidypockets.input.MouseEvt(a.tidypockets$left() + 12, a.tidypockets$top() + 12, MIDDLE, 0);
                io.github.profetgit.tidypockets.Compat.mouseClicked(mc.gui.screen(), e, false);
                io.github.profetgit.tidypockets.Compat.mouseReleased(mc.gui.screen(), e);
            })
            .waitTicks(4)
            .check("creative inv: middle-click on the background sorts", mc -> {
                List<Slot> cobble = mainSlots(mc).stream().filter(sl -> sl.getItem().is(Items.COBBLESTONE)).toList();
                return cobble.size() == 1 && cobble.get(0).getItem().getCount() == 22 ? null : "cobblestone stacks " + cobble.stream().map(Slot::getItem).toList();
            })
            .server(Scenarios::snapshotPlayer)
            .check("creative inv: server in sync", Scenarios::serverMatches)
            .capture("creative-trash", 14)
            .run(mc -> {
                int dirt = -1;
                for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) if (mc.player.getInventory().getItem(i).is(Items.DIRT)) dirt = i;
                SlotLocks.toggle(dirt, mc.player.getInventory().getItem(dirt));
                List<Slot> slots = creativeMenu(mc);
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                io.github.profetgit.tidypockets.input.MouseEvt e = at(mc, slots.get(slots.size() - 1), LEFT, io.github.profetgit.tidypockets.Compat.MOD_SHIFT);
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
            })
            .waitTicks(4)
            .check("creative inv: trash-can clear keeps the locked stack", mc -> {
                int items = 0, dirt = 0;
                for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) {
                    ItemStack st = mc.player.getInventory().getItem(i);
                    if (!st.isEmpty()) items++;
                    if (st.is(Items.DIRT)) dirt += st.getCount();
                }
                return items == 1 && dirt == 32 ? null : items + " stacks left, dirt " + dirt;
            })
            .server(Scenarios::snapshotPlayer)
            .check("creative inv: server in sync after the clear", Scenarios::serverMatches)
            .run(mc -> {
                for (int i = 0; i < Inventory.INVENTORY_SIZE; i++) if (SlotLocks.isLocked(i)) SlotLocks.toggle(i, ItemStack.EMPTY);
                mc.player.closeContainer();
            })
            .waitTicks(5);
    }

    /** Item tabs: shift-drag over the grid fills the inventory; the hotbar row below it is never dragged over. */
    private static void creativeItemTabs(Script s) {
        ItemStack[] grid = new ItemStack[4];
        resetInventory(s, inv -> inv.setItem(0, new ItemStack(Items.DIAMOND_SWORD)));
        s.run(mc -> SlotLocks.toggle(0, mc.player.getInventory().getItem(0)));
        openCreative(s, CreativeModeTab.Type.CATEGORY);
        s.capture("creative-grab", 12)
            .run(mc -> {
                for (int i = 0; i < grid.length; i++) grid[i] = creativeMenu(mc).get(i).getItem().copy();
                shiftDrag(mc, creativeMenu(mc).get(0), creativeMenu(mc).get(1), creativeMenu(mc).get(2));
            })
            .waitTicks(4)
            .check("creative items: shift-drag puts a full stack of each item in the hotbar", mc -> {
                for (int i = 0; i < 3; i++) {
                    ItemStack st = mc.player.getInventory().getItem(i + 1);
                    if (!ItemStack.isSameItemSameComponents(st, grid[i]) || st.getCount() != st.getMaxStackSize()) return "hotbar " + (i + 1) + " = " + st + ", want " + grid[i];
                }
                return mc.player.containerMenu.getCarried().isEmpty() ? null : "cursor " + mc.player.containerMenu.getCarried();
            })
            .server(Scenarios::snapshotPlayer)
            .check("creative items: server in sync", Scenarios::serverMatches)
            .run(mc -> shiftDrag(mc, creativeMenu(mc).get(3), playerSlot(mc, 0), playerSlot(mc, 1)))
            .waitTicks(4)
            .check("creative items: a grid shift-drag leaves the hotbar row alone", mc ->
                mc.player.getInventory().getItem(0).is(Items.DIAMOND_SWORD) && ItemStack.isSameItemSameComponents(mc.player.getInventory().getItem(1), grid[0])
                    ? null : "hotbar 0 = " + mc.player.getInventory().getItem(0) + ", 1 = " + mc.player.getInventory().getItem(1))
            .run(mc -> mc.player.containerMenu.setCarried(ItemStack.EMPTY))
            .capture("creative-delete", 12)
            .run(mc -> shiftDrag(mc, playerSlot(mc, 0), playerSlot(mc, 1), playerSlot(mc, 2), creativeMenu(mc).get(3), playerSlot(mc, 3)))
            .waitTicks(4)
            .check("creative items: a hotbar shift-drag deletes every unlocked item passed", mc -> {
                Inventory inv = mc.player.getInventory();
                for (int i = 1; i <= 3; i++) if (!inv.getItem(i).isEmpty()) return "hotbar " + i + " = " + inv.getItem(i);
                for (int i = 4; i < Inventory.INVENTORY_SIZE; i++) if (!inv.getItem(i).isEmpty()) return "grid item grabbed into slot " + i + ": " + inv.getItem(i);
                return inv.getItem(0).is(Items.DIAMOND_SWORD) && mc.player.containerMenu.getCarried().isEmpty() ? null
                    : "hotbar 0 = " + inv.getItem(0) + ", cursor " + mc.player.containerMenu.getCarried();
            })
            .server(Scenarios::snapshotPlayer)
            .check("creative items: server in sync after deleting", Scenarios::serverMatches)
            .run(mc -> {
                AbstractContainerScreen<?> scr = (AbstractContainerScreen<?>) mc.gui.screen();
                io.github.profetgit.tidypockets.input.MouseEvt e = at(mc, playerSlot(mc, 0), LEFT, io.github.profetgit.tidypockets.Compat.MOD_SHIFT);
                io.github.profetgit.tidypockets.Compat.mouseClicked(scr, e, false);
                io.github.profetgit.tidypockets.Compat.mouseReleased(scr, e);
            })
            .waitTicks(4)
            .check("creative items: shift-click can't delete a locked hotbar item", mc -> mc.player.getInventory().getItem(0).is(Items.DIAMOND_SWORD)
                ? null : "hotbar 0 = " + mc.player.getInventory().getItem(0))
            .run(mc -> {
                SlotLocks.toggle(0, ItemStack.EMPTY);
                mc.player.closeContainer();
            })
            .waitTicks(5);
    }
}
