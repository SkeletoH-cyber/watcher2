package dev.watcher;

import net.minecraft.block.*;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.enums.DoubleBlockHalf;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.random.Random;

/** Builds the whole prepared location in the flat forest dimension. The hut is at 0,0, its door faces south. */
public final class Builder {
    public static final int FLOOR = -20;
    private static final int RADIUS = 96;

    public static BlockPos build(ServerWorld w) {
        BlockPos c = new BlockPos(0, FLOOR, 0);
        Random r = Random.create(w.getSeed());
        ground(w, c, r);
        forest(w, c, r);
        clear(w, c, -13, -10, 22, 18);
        hut(w, c);
        pond(w, c.add(-2, 0, 14), r);
        woodpiles(w, c.add(-12, 0, -1));
        clear(w, c, -38, -6, -22, 12);
        garden(w, c.add(-30, 0, 3), r);
        clear(w, c, 22, 24, 38, 40);
        graveyard(w, c.add(30, 0, 32), r);
        clear(w, c, -34, -40, -22, -28);
        well(w, c.add(-28, 0, -34));
        clear(w, c, 30, -36, 40, -26);
        camp(w, c.add(35, 0, -31));
        path(w, c, r, 0, 6, 0, 11);
        path(w, c, r, -4, 7, -30, 9);
        path(w, c, r, 4, 7, 30, 26);
        path(w, c, r, -8, -9, -28, -30);
        path(w, c, r, 6, 7, 17, 13);
        path(w, c, r, 18, -3, 35, -27);
        mine(w, c.add(17, 0, 7), r);
        return c;
    }

    private static void ground(ServerWorld w, BlockPos c, Random r) {
        for (int x = -RADIUS; x <= RADIUS; x++) for (int z = -RADIUS; z <= RADIUS; z++) {
            if (x * x + z * z > RADIUS * RADIUS) continue;
            int n = r.nextInt(12);
            if (n < 3) set(w, c.add(x, 0, z), Blocks.PODZOL);
            else if (n == 3) set(w, c.add(x, 0, z), Blocks.COARSE_DIRT);
            n = r.nextInt(30);
            if (n < 3) set(w, c.add(x, 1, z), Blocks.FERN);
            else if (n == 3) set(w, c.add(x, 1, z), Blocks.SHORT_GRASS);
            else if (n == 4 && r.nextInt(5) == 0) set(w, c.add(x, 1, z), Blocks.DEAD_BUSH);
        }
    }

    private static void forest(ServerWorld w, BlockPos c, Random r) {
        for (int x = -RADIUS; x <= RADIUS; x += 6) for (int z = -RADIUS; z <= RADIUS; z += 6) {
            int tx = x + r.nextInt(3) - 1, tz = z + r.nextInt(3) - 1;
            int d = tx * tx + tz * tz;
            if (d > RADIUS * RADIUS || d < 18 * 18 || (d < 50 * 50 && r.nextInt(4) == 0)) continue;
            tree(w, c.add(tx, 0, tz), r, 7 + r.nextInt(4) + (d > 55 * 55 ? 2 : 0));
        }
    }

    private static void tree(ServerWorld w, BlockPos base, Random r, int height) {
        BlockState leaves = Blocks.DARK_OAK_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        for (int y = height - 3; y <= height + 1; y++) {
            int rad = y > height ? 2 : y == height - 3 ? 3 : 4;
            for (int x = -rad; x <= rad + 1; x++) for (int z = -rad; z <= rad + 1; z++) {
                double dx = x - 0.5, dz = z - 0.5;
                if (dx * dx + dz * dz <= rad * rad + r.nextInt(5)) w.setBlockState(base.add(x, y, z), leaves, 18);
            }
        }
        for (int y = 1; y <= height; y++) for (int x = 0; x < 2; x++) for (int z = 0; z < 2; z++)
            set(w, base.add(x, y, z), Blocks.DARK_OAK_LOG);
        set(w, base.add(-1, 1, 0), Blocks.DARK_OAK_WOOD);
        set(w, base.add(2, 1, 1), Blocks.DARK_OAK_WOOD);
    }

    private static void clear(ServerWorld w, BlockPos c, int x1, int z1, int x2, int z2) {
        for (int x = x1; x <= x2; x++) for (int z = z1; z <= z2; z++) for (int y = 1; y <= 16; y++)
            if (!w.getBlockState(c.add(x, y, z)).isAir()) set(w, c.add(x, y, z), Blocks.AIR);
    }

    /** Roof height for each distance from the middle: stepped strips with log ends, like a layered chalet. */
    private static int roof(int ax) {
        return ax <= 1 ? 11 : ax <= 3 ? 9 : ax <= 5 ? 7 : ax <= 7 ? 5 : 4;
    }

    private static void hut(ServerWorld w, BlockPos c) {
        BlockState end = Blocks.STRIPPED_SPRUCE_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.Z);
        BlockState snow = Blocks.SMOOTH_QUARTZ_SLAB.getDefaultState();
        for (int x = -8; x <= 8; x++) {
            int h = roof(Math.abs(x));
            for (int z = -6; z <= 5; z++) {
                set(w, c.add(x, h, z), Blocks.DARK_OAK_PLANKS);
                w.setBlockState(c.add(x, h + 1, z), snow, 18);
                if (Math.abs(x) % 2 == 1 || Math.abs(x) == 8) for (int y = h - 1; y < h; y++)
                    if (z == 5 || z == -6) w.setBlockState(c.add(x, y, z), end, 18);
            }
            w.setBlockState(c.add(x, h, 5), end, 18);
            w.setBlockState(c.add(x, h, -6), end, 18);
        }
        for (int x = -7; x <= 7; x++) for (int z = -5; z <= 4; z++) {
            int h = roof(Math.abs(x));
            set(w, c.add(x, 0, z), Blocks.SPRUCE_PLANKS);
            if (Math.abs(x) == 7 || z == -5 || z == 4)
                for (int y = 1; y < h; y++) set(w, c.add(x, y, z), y % 4 == 0 ? Blocks.SPRUCE_PLANKS : Blocks.DARK_OAK_PLANKS);
        }
        // close the gaps between roof steps on the sides
        for (int x : new int[]{-6, -4, -2, 2, 4, 6}) for (int z = -5; z <= 4; z++) {
            int low = roof(Math.abs(x)), high = roof(Math.abs(x) - 1);
            for (int y = low + 1; y < high; y++) set(w, c.add(x, y, z), Blocks.DARK_OAK_PLANKS);
        }
        for (int x : new int[]{-3, 3}) for (int y = 1; y <= 8; y++) set(w, c.add(x, y, 5), y == 1 ? Blocks.MOSSY_COBBLESTONE : y % 3 == 0 ? Blocks.ANDESITE : Blocks.COBBLESTONE);
        for (int x = -2; x <= 2; x++) for (int y = 5; y <= 8; y++) set(w, c.add(x, y, 4), Blocks.GLASS);
        for (int x = -2; x <= 2; x++) set(w, c.add(x, 4, 5), Blocks.DARK_OAK_SLAB);
        for (int x : new int[]{-6, -5, 5}) for (int y = 1; y <= 3; y++) set(w, c.add(x, y, 4), Blocks.GLASS);
        set(w, c.add(-4, 3, 5), Blocks.LANTERN);
        set(w, c.add(-4, 2, 5), Blocks.SPRUCE_FENCE);
        set(w, c.add(4, 3, 5), Blocks.LANTERN);
        set(w, c.add(4, 2, 5), Blocks.SPRUCE_FENCE);
        BlockState hedge = Blocks.AZALEA_LEAVES.getDefaultState().with(LeavesBlock.PERSISTENT, true);
        for (int x : new int[]{-7, -6, -5, -4, 4, 5, 6, 7}) w.setBlockState(c.add(x, 1, 6), hedge, 18);
        for (int x = -2; x <= 2; x++) for (int z = 5; z <= 7; z++) set(w, c.add(x, 0, z), Blocks.COBBLESTONE);
        BlockState door = Blocks.DARK_OAK_DOOR.getDefaultState().with(DoorBlock.FACING, Direction.NORTH);
        w.setBlockState(c.add(0, 1, 4), door.with(DoorBlock.HALF, DoubleBlockHalf.LOWER), 18);
        w.setBlockState(c.add(0, 2, 4), door.with(DoorBlock.HALF, DoubleBlockHalf.UPPER), 18);
        // chimney with smoke
        for (int y = 1; y <= 14; y++) set(w, c.add(4, y, -3), Blocks.BRICKS);
        set(w, c.add(4, 15, -3), Blocks.CAMPFIRE);
        // inside
        set(w, c.add(-6, 1, -4), Blocks.CRAFTING_TABLE);
        set(w, c.add(-5, 1, -4), Blocks.FURNACE);
        set(w, c.add(-4, 1, -4), Blocks.BARREL);
        for (int y = 1; y <= 3; y++) { set(w, c.add(6, y, -4), Blocks.BOOKSHELF); set(w, c.add(5, y, -4), Blocks.BOOKSHELF); }
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 1; z++) set(w, c.add(x, 1, z), Blocks.BROWN_CARPET);
        set(w, c.add(-6, 1, 3), Blocks.LANTERN);
        set(w, c.add(6, 1, 3), Blocks.LANTERN);
        chest(w, c.add(2, 1, -4), new ItemStack(Items.TORCH, 24), new ItemStack(Items.LANTERN, 2), new ItemStack(Items.BREAD, 16),
                new ItemStack(Items.STONE_PICKAXE), new ItemStack(Items.STONE_AXE), new ItemStack(Items.STONE_SWORD), new ItemStack(Items.RED_BED));
    }

    private static void pond(ServerWorld w, BlockPos c, Random r) {
        for (int x = -10; x <= 10; x++) for (int z = -4; z <= 4; z++) {
            double d = x * x / 100.0 + z * z / 16.0;
            if (d > 1) continue;
            set(w, c.add(x, 1, z), Blocks.AIR);
            set(w, c.add(x, 0, z), Blocks.WATER);
            set(w, c.add(x, -1, z), d < 0.6 ? Blocks.WATER : Blocks.CLAY);
            set(w, c.add(x, -2, z), Blocks.MUD);
            if (r.nextInt(12) == 0) set(w, c.add(x, 1, z), Blocks.LILY_PAD);
        }
    }

    private static void woodpiles(ServerWorld w, BlockPos c) {
        BlockState log = Blocks.SPRUCE_LOG.getDefaultState().with(PillarBlock.AXIS, Direction.Axis.X);
        for (int y = 1; y <= 3; y++) for (int z = y - 1; z <= 5 - y; z++) for (int x = 0; x < 3; x++) w.setBlockState(c.add(x, y, z), log, 18);
        set(w, c.add(1, 1, 6), Blocks.STRIPPED_OAK_LOG);
        set(w, c.add(3, 1, 7), Blocks.OAK_LOG);
    }

    private static void garden(ServerWorld w, BlockPos c, Random r) {
        for (int x = -6; x <= 6; x++) for (int z = -5; z <= 5; z++) {
            if (Math.abs(x) == 6 || Math.abs(z) == 5) { if (r.nextInt(5) != 0) set(w, c.add(x, 1, z), Blocks.OAK_FENCE); continue; }
            set(w, c.add(x, 0, z), z % 2 == 0 ? Blocks.COARSE_DIRT : Blocks.ROOTED_DIRT);
            int n = r.nextInt(10);
            if (n < 3) set(w, c.add(x, 1, z), Blocks.DEAD_BUSH);
            else if (n == 3) set(w, c.add(x, 1, z), Blocks.COBWEB);
            else if (n == 4 && r.nextInt(3) == 0) set(w, c.add(x, 1, z), Blocks.PUMPKIN);
        }
        // scarecrow
        set(w, c.add(0, 1, 0), Blocks.OAK_FENCE);
        set(w, c.add(0, 2, 0), Blocks.HAY_BLOCK);
        set(w, c.add(-1, 2, 0), Blocks.OAK_FENCE);
        set(w, c.add(1, 2, 0), Blocks.OAK_FENCE);
        set(w, c.add(0, 3, 0), Blocks.CARVED_PUMPKIN);
    }

    private static void graveyard(ServerWorld w, BlockPos c, Random r) {
        for (int x = -6; x <= 6; x += 3) for (int z = -5; z <= 5; z += 5) {
            set(w, c.add(x, 0, z + 1), Blocks.COARSE_DIRT);
            set(w, c.add(x, 0, z + 2), Blocks.COARSE_DIRT);
            set(w, c.add(x, 1, z), r.nextBoolean() ? Blocks.MOSSY_COBBLESTONE_WALL : Blocks.COBBLESTONE_WALL);
            if (r.nextInt(3) == 0) set(w, c.add(x, 1, z + 1), Blocks.SOUL_LANTERN);
        }
    }

    private static void well(ServerWorld w, BlockPos c) {
        for (int x = -2; x <= 2; x++) for (int z = -2; z <= 2; z++) {
            boolean inner = Math.abs(x) <= 1 && Math.abs(z) <= 1;
            if (!inner) set(w, c.add(x, 1, z), Blocks.MOSSY_STONE_BRICKS);
            else for (int y = 0; y >= -8; y--) set(w, c.add(x, y, z), y < -5 ? Blocks.WATER : Blocks.AIR);
        }
        for (int x : new int[]{-2, 2}) for (int y = 2; y <= 4; y++) set(w, c.add(x, y, 0), Blocks.SPRUCE_FENCE);
        for (int x = -2; x <= 2; x++) set(w, c.add(x, 5, 0), Blocks.SPRUCE_SLAB);
        set(w, c.add(0, 4, 0), Blocks.CHAIN);
    }

    private static void camp(ServerWorld w, BlockPos c) {
        w.setBlockState(c.add(0, 1, 0), Blocks.CAMPFIRE.getDefaultState().with(CampfireBlock.LIT, false), 18);
        for (int i = -1; i <= 1; i++) { set(w, c.add(i, 1, 3), Blocks.OAK_LOG); set(w, c.add(3, 1, i), Blocks.OAK_LOG); }
        for (int z = -4; z <= -2; z++) { set(w, c.add(-2, 1, z), Blocks.BROWN_WOOL); set(w, c.add(-1, 2, z), Blocks.BROWN_WOOL); set(w, c.add(0, 1, z), Blocks.BROWN_WOOL); }
        chest(w, c.add(-1, 1, -3), new ItemStack(Items.BONE, 4), new ItemStack(Items.MAP), new ItemStack(Items.TORCH, 3));
    }

    private static void path(ServerWorld w, BlockPos c, Random r, int x1, int z1, int x2, int z2) {
        int n = Math.max(Math.abs(x2 - x1), Math.abs(z2 - z1));
        for (int i = 0; i <= n; i++) for (int dx = 0; dx <= 1; dx++) {
            BlockPos p = c.add(x1 + (x2 - x1) * i / n + dx, 0, z1 + (z2 - z1) * i / n);
            if (r.nextInt(5) == 0 || !w.getBlockState(p).getFluidState().isEmpty()) continue;
            if (w.getBlockState(p).isOf(Blocks.SPRUCE_PLANKS) || w.getBlockState(p.up()).isOf(Blocks.DARK_OAK_LOG)) continue;
            set(w, p.up(), Blocks.AIR);
            set(w, p, Blocks.DIRT_PATH);
        }
    }

    private static Block rock(Random r) {
        int n = r.nextInt(12);
        return n < 4 ? Blocks.DEEPSLATE : n < 6 ? Blocks.COBBLED_DEEPSLATE : n < 8 ? Blocks.TUFF : n < 9 ? Blocks.MOSSY_COBBLESTONE : n < 11 ? Blocks.STONE : Blocks.DEEPSLATE_IRON_ORE;
    }

    /** Hollow box with a rock shell. Coordinates are relative to o. */
    private static void room(ServerWorld w, BlockPos o, Random r, int x1, int z1, int x2, int z2, int height) {
        for (int x = x1 - 1; x <= x2 + 1; x++) for (int z = z1 - 1; z <= z2 + 1; z++) for (int y = 0; y <= height + 1; y++) {
            boolean wall = x < x1 || x > x2 || z < z1 || z > z2 || y == 0 || y == height + 1;
            if (!wall) set(w, o.add(x, y, z), Blocks.AIR);
            else if (!w.getBlockState(o.add(x, y, z)).isAir() || y == 0) set(w, o.add(x, y, z), rock(r));
        }
    }

    private static void support(ServerWorld w, BlockPos p) {
        for (int y = 1; y <= 4; y++) { set(w, p.add(-2, y, 0), Blocks.DARK_OAK_FENCE); set(w, p.add(2, y, 0), Blocks.DARK_OAK_FENCE); }
        for (int x = -2; x <= 2; x++) set(w, p.add(x, 4, 0), Blocks.DARK_OAK_PLANKS);
    }

    private static void mine(ServerWorld w, BlockPos m, Random r) {
        // rocky mound and timber frame around the entrance
        for (int x = -5; x <= 5; x++) for (int z = -7; z <= 0; z++) for (int y = 1; y <= 7; y++)
            if (x * x / 25.0 + (z + 1) * (z + 1) / 40.0 + y * y / 49.0 <= 1) set(w, m.add(x, y, z), rock(r));
        for (int i = 0; i <= 18; i++) {
            BlockPos s = m.add(0, -i, -i);
            for (int x = -2; x <= 2; x++) for (int y = 0; y <= 5; y++) {
                if (Math.abs(x) == 2 || y == 0 || y == 5) { if (i > 3 || y == 0) set(w, s.add(x, y, 0), rock(r)); }
                else set(w, s.add(x, y, 0), Blocks.AIR);
            }
            for (int x = -1; x <= 1; x++) w.setBlockState(s.add(x, 0, 0), Blocks.COBBLED_DEEPSLATE_STAIRS.getDefaultState().with(StairsBlock.FACING, Direction.SOUTH), 18);
            if (i % 6 == 5) set(w, s.add(1, 4, 0), Blocks.COBWEB);
        }
        for (int y = 1; y <= 4; y++) { set(w, m.add(-2, y, 0), Blocks.DARK_OAK_LOG); set(w, m.add(2, y, 0), Blocks.DARK_OAK_LOG); }
        for (int x = -2; x <= 2; x++) set(w, m.add(x, 5, 0), Blocks.DARK_OAK_LOG);
        set(w, m.add(-3, 1, 1), Blocks.DARK_OAK_FENCE);
        set(w, m.add(-3, 2, 1), Blocks.SOUL_LANTERN);

        BlockPos g = m.add(0, -18, -19);
        room(w, g, r, -2, -40, 2, 0, 4);          // main gallery
        room(w, g, r, -14, -14, -3, -12, 4);      // west tunnel
        room(w, g, r, -20, -18, -15, -8, 4);      // flooded room
        room(w, g, r, 3, -27, 14, -25, 4);        // east tunnel to a collapse
        room(w, g, r, -7, -56, 7, -41, 6);        // the lair
        for (int z = 0; z >= -38; z--) {
            set(w, g.add(0, 1, z), r.nextInt(9) == 0 ? Blocks.AIR : Blocks.RAIL);
            if (z % 6 == -3) support(w, g.add(0, 0, z));
            if (z % 18 == -9) set(w, g.add(2, 1, z), Blocks.SOUL_LANTERN);
            if (r.nextInt(3) == 0) set(w, g.add(r.nextBoolean() ? -2 : 2, 1 + r.nextInt(4), z), Blocks.COBWEB);
        }
        for (int x = -20; x <= -16; x++) for (int z = -18; z <= -8; z++) set(w, g.add(x, 0, z), Blocks.WATER);
        for (int x = 11; x <= 14; x++) for (int z = -27; z <= -25; z++) for (int y = 1; y <= 4; y++)
            if (y <= x - 10 || r.nextInt(3) == 0) set(w, g.add(x, y, z), Blocks.COBBLED_DEEPSLATE);
        chest(w, g.add(10, 1, -27), new ItemStack(Items.IRON_INGOT, 7), new ItemStack(Items.TORCH, 16), new ItemStack(Items.IRON_PICKAXE));
        for (int i = 0; i < 45; i++) {
            BlockPos p = g.add(r.nextInt(15) - 7, 1, -56 + r.nextInt(16));
            int n = r.nextInt(8);
            set(w, p, n < 4 ? Blocks.BONE_BLOCK : n == 4 ? Blocks.SKELETON_SKULL : Blocks.COBWEB);
        }
        for (int x : new int[]{-5, 5}) for (int z : new int[]{-54, -44})
            w.setBlockState(g.add(x, 1, z), Blocks.RED_CANDLE.getDefaultState().with(CandleBlock.CANDLES, 3).with(CandleBlock.LIT, true), 18);
        chest(w, g.add(0, 1, -56), new ItemStack(Items.GOLDEN_APPLE, 3), new ItemStack(Items.DIAMOND, 4), new ItemStack(Items.IRON_SWORD));
    }

    private static void chest(ServerWorld w, BlockPos pos, ItemStack... items) {
        set(w, pos, Blocks.CHEST);
        if (w.getBlockEntity(pos) instanceof ChestBlockEntity chest)
            for (int i = 0; i < items.length; i++) chest.setStack(i * 3 + 1, items[i]);
    }

    private static void set(ServerWorld w, BlockPos pos, Block b) {
        w.setBlockState(pos, b.getDefaultState(), 18);
    }
}
