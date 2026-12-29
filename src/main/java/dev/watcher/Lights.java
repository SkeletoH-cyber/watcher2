package dev.watcher;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.block.Blocks;
import net.minecraft.block.LightBlock;
import net.minecraft.item.Items;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

/** Held torches and lanterns light the way, using temporary invisible light blocks. */
public final class Lights {
    private record Spot(ServerWorld world, BlockPos pos) {}
    private static final Map<UUID, Spot> SPOTS = new HashMap<>();

    public static boolean holdsLight(ServerPlayerEntity p) {
        return p.getMainHandStack().isOf(Items.TORCH) || p.getOffHandStack().isOf(Items.TORCH)
                || p.getMainHandStack().isOf(Items.LANTERN) || p.getOffHandStack().isOf(Items.LANTERN);
    }

    public static void update(ServerPlayerEntity p) {
        ServerWorld world = p.getServerWorld();
        BlockPos pos = p.getBlockPos().up();
        Spot old = SPOTS.get(p.getUuid());
        boolean want = holdsLight(p) && !p.isSpectator()
                && (world.getBlockState(pos).isAir() || (old != null && old.world() == world && old.pos().equals(pos)));
        if (old != null && (!want || old.world() != world || !old.pos().equals(pos))) remove(p.getServer(), p.getUuid());
        if (want && !world.getBlockState(pos).isOf(Blocks.LIGHT) && world.getBlockState(pos).isAir()) {
            world.setBlockState(pos, Blocks.LIGHT.getDefaultState().with(LightBlock.LEVEL_15, 13), 3);
            SPOTS.put(p.getUuid(), new Spot(world, pos.toImmutable()));
            save(p.getServer());
        }
    }

    public static void remove(MinecraftServer server, UUID id) {
        Spot s = SPOTS.remove(id);
        if (s != null && s.world().getBlockState(s.pos()).isOf(Blocks.LIGHT)) s.world().removeBlock(s.pos(), false);
        save(server);
    }

    public static void clear(MinecraftServer server) {
        for (UUID id : SPOTS.keySet().toArray(new UUID[0])) remove(server, id);
    }

    public static void cleanLeftovers(MinecraftServer server) {
        SPOTS.clear();
        for (long l : State.get(server).lights) {
            BlockPos pos = BlockPos.fromLong(l);
            if (server.getWorld(Watcher.FOREST).getBlockState(pos).isOf(Blocks.LIGHT)) server.getWorld(Watcher.FOREST).removeBlock(pos, false);
        }
    }

    private static void save(MinecraftServer server) {
        State st = State.get(server);
        st.lights = SPOTS.values().stream().filter(s -> s.world().getRegistryKey() == Watcher.FOREST)
                .mapToLong(s -> s.pos().asLong()).toArray();
        st.markDirty();
    }
}
