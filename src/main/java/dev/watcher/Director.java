package dev.watcher;

import java.util.List;
import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.DoorBlock;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.command.ServerCommandSource;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.GameRules;
import net.minecraft.world.World;

/** Studies the player and decides what the Watcher does next. */
public final class Director {
    private static WatcherEntity current;
    private static int cooldown = 1200;
    private static int lastPhase;

    public static void tick(MinecraftServer server) {
        List<ServerPlayerEntity> players = server.getPlayerManager().getPlayerList();
        if (players.isEmpty()) return;
        State st = State.get(server);
        ServerWorld over = server.getOverworld();
        ServerWorld forest = server.getWorld(Watcher.FOREST);
        if (forest == null) return;
        if (!st.built) {
            st.hut = Builder.build(forest);
            st.built = true;
            st.startDay = over.getTimeOfDay() / 24000;
            over.setTimeOfDay(st.startDay * 24000 + 13500);
            over.getGameRules().get(GameRules.DO_MOB_SPAWNING).set(false, server);
            st.markDirty();
        }
        if (server.getTicks() % 5 == 0) {
            for (ServerPlayerEntity p : players) {
                if (p.isCreative() || p.isSpectator() || !p.isAlive()) continue;
                boolean inForest = p.getServerWorld().getRegistryKey() == Watcher.FOREST;
                double dx = p.getX() - 0.5, dz = p.getZ() - 0.5;
                if (!inForest) {
                    home(p, st);
                    p.sendMessage(Text.translatable("watcher.msg.start"), false);
                } else if (dx * dx + dz * dz > (double) Config.forestRadius * Config.forestRadius) {
                    home(p, st);
                    p.sendMessage(Text.translatable("watcher.msg.leash"), true);
                }
            }
        }
        if (server.getTicks() % 4 == 0) players.forEach(Lights::update);
        if (server.getTicks() % 20 != 0) return;

        for (ServerPlayerEntity p : players) study(p, st);
        ServerPlayerEntity target = players.stream()
                .filter(p -> p.getServerWorld().getRegistryKey() == Watcher.FOREST && !p.isSpectator() && p.isAlive())
                .findFirst().orElse(null);
        if (target == null) return;

        int phase = phase(forest, st);
        if (phase != lastPhase) {
            if (lastPhase != 0 && phase > 1) target.sendMessage(Text.translatable("watcher.msg.phase" + phase), false);
            lastPhase = phase;
        }
        if (current != null && current.isRemoved()) current = null;
        if (current != null) return;
        cooldown -= 20;
        if (cooldown > 0) return;
        act(target, st, phase);
        int base = phase == 1 ? 2400 : phase == 2 ? 1600 : phase == 3 ? 1400 : 1200;
        cooldown = base + over.random.nextInt(base);
    }

    public static int phase(ServerWorld w, State st) {
        if (st.forcedPhase > 0) return st.forcedPhase;
        long day = w.getTimeOfDay() / 24000 - st.startDay;
        return day >= Config.attackDay ? 4 : day >= Config.huntDay ? 3 : day >= Config.provokeDay ? 2 : 1;
    }

    private static void study(ServerPlayerEntity p, State st) {
        ServerWorld w = p.getServerWorld();
        if (w.getRegistryKey() != Watcher.FOREST) return;
        BlockPos pos = p.getBlockPos();
        if (w.getLightLevel(pos) >= 8) st.light++; else st.dark++;
        if (pos.getY() < st.hut.getY() - 4) st.mine++;
        if (inHut(pos, st)) st.home++;
        if (p.isSprinting()) st.run++;
        st.markDirty();
    }

    private static void home(ServerPlayerEntity p, State st) {
        BlockPos h = st.hut;
        p.fallDistance = 0;
        p.teleport(p.getServer().getWorld(Watcher.FOREST), h.getX() + 0.5, h.getY() + 1, h.getZ() + 0.5, 0f, 0f);
        p.setSpawnPoint(Watcher.FOREST, h.up(), 0f, true, false);
    }

    public static boolean inHut(BlockPos p, State st) {
        BlockPos h = st.hut;
        return Math.abs(p.getX() - h.getX()) <= 6 && p.getZ() - h.getZ() >= -4 && p.getZ() - h.getZ() <= 3 && p.getY() > h.getY() && p.getY() < h.getY() + 9;
    }

    private static void act(ServerPlayerEntity p, State st, int phase) {
        ServerWorld w = p.getServerWorld();
        boolean hut = inHut(p.getBlockPos(), st);
        boolean likesLight = st.light > st.dark;
        if (phase == 1) {
            // learns from a distance; shy if you like to stare back
            spawn(p, WatcherEntity.Plan.WATCH, st.stare > 20 ? 28 : 20, st);
        } else if (phase == 2) {
            if (hut) knock(p, st);
            else if (likesLight && w.random.nextBoolean()) snuff(p);
            else if (st.run > 120 && w.random.nextBoolean()) spawn(p, WatcherEntity.Plan.AMBUSH, 14, st);
            else {
                sound(p, behind(p, 4), Watcher.BREATH, 0.8f);
                spawn(p, WatcherEntity.Plan.WATCH, 12, st);
            }
        } else if (phase == 3) {
            if (hut) { knock(p, st); if (w.random.nextBoolean()) openDoor(p, st); }
            else {
                if (likesLight) snuff(p);
                spawn(p, WatcherEntity.Plan.STALK, 18, st);
            }
        } else {
            if (hut) openDoor(p, st);
            snuff(p);
            spawn(p, WatcherEntity.Plan.ATTACK, 14, st);
        }
    }

    private static void knock(ServerPlayerEntity p, State st) {
        sound(p, st.hut.add(0, 1, 4), Watcher.KNOCK, 1.4f);
        p.sendMessage(Text.translatable("watcher.msg.knock"), true);
    }

    private static void openDoor(ServerPlayerEntity p, State st) {
        ServerWorld w = p.getServerWorld();
        BlockPos pos = st.hut.add(0, 1, 4);
        BlockState s = w.getBlockState(pos);
        if (s.getBlock() instanceof DoorBlock door) door.setOpen(null, w, s, pos, true);
    }

    /** Knocks nearby torches and lanterns off; they drop as items, nothing is lost. */
    private static void snuff(ServerPlayerEntity p) {
        ServerWorld w = p.getServerWorld();
        int left = 3;
        for (BlockPos pos : BlockPos.iterateOutwards(p.getBlockPos(), 8, 4, 8)) {
            BlockState s = w.getBlockState(pos);
            if (s.isOf(Blocks.TORCH) || s.isOf(Blocks.WALL_TORCH) || s.isOf(Blocks.LANTERN)) {
                Block.dropStacks(s, w, pos);
                w.removeBlock(pos, false);
                sound(p, pos, Watcher.IGNITE, 1f);
                if (--left == 0) break;
            }
        }
    }

    private static boolean spawn(ServerPlayerEntity p, WatcherEntity.Plan plan, int distance, State st) {
        ServerWorld w = p.getServerWorld();
        for (int attempt = 0; attempt < 60; attempt++) {
            double spread = plan == WatcherEntity.Plan.AMBUSH ? 0 : 180;
            double yaw = Math.toRadians(p.getYaw() + spread + (w.random.nextDouble() - 0.5) * (attempt < 30 ? 140 : 360));
            double d = Math.max(6, distance - attempt / 6);
            int x = (int) Math.floor(p.getX() - Math.sin(yaw) * d);
            int z = (int) Math.floor(p.getZ() + Math.cos(yaw) * d);
            for (int dy = 4; dy >= -5; dy--) {
                BlockPos pos = new BlockPos(x, p.getBlockY() + dy, z);
                if (inHut(pos, st) || !w.getBlockState(pos.down()).isSolidBlock(w, pos.down())) continue;
                if (!w.isSpaceEmpty(Watcher.ENTITY.getDimensions().getBoxAt(x + 0.5, pos.getY(), z + 0.5))) continue;
                WatcherEntity e = Watcher.ENTITY.create(w);
                if (e == null) return false;
                e.refreshPositionAndAngles(x + 0.5, pos.getY(), z + 0.5, p.getYaw() + 180, 0);
                e.begin(p, plan);
                w.spawnEntity(e);
                current = e;
                return true;
            }
        }
        return false;
    }

    private static BlockPos behind(ServerPlayerEntity p, int d) {
        Vec3d look = p.getRotationVec(1f);
        return BlockPos.ofFloored(p.getX() - look.x * d, p.getY(), p.getZ() - look.z * d);
    }

    private static void sound(ServerPlayerEntity p, BlockPos pos, SoundEvent s, float volume) {
        p.getServerWorld().playSound(null, pos, s, SoundCategory.HOSTILE, volume, 0.9f + p.getRandom().nextFloat() * 0.2f);
    }

    static int setPhase(ServerCommandSource src, int n) {
        State st = State.get(src.getServer());
        st.forcedPhase = n;
        st.markDirty();
        cooldown = 0;
        src.sendFeedback(() -> Text.literal("Watcher phase " + n), false);
        return 1;
    }

    static int force(ServerCommandSource src) {
        if (current != null) current.discard();
        current = null;
        cooldown = 0;
        return 1;
    }

    static int habits(ServerCommandSource src) {
        State s = State.get(src.getServer());
        src.sendFeedback(() -> Text.literal("light " + s.light + " / dark " + s.dark + " / mine " + s.mine
                + " / home " + s.home + " / run " + s.run + " / stare " + s.stare + " / hits " + s.hits), false);
        return 1;
    }
}
