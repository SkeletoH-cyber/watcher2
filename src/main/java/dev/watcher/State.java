package dev.watcher;

import net.minecraft.nbt.NbtCompound;
import net.minecraft.registry.RegistryWrapper;
import net.minecraft.server.MinecraftServer;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.PersistentState;

public class State extends PersistentState {
    public boolean built;
    public BlockPos hut = BlockPos.ORIGIN;
    public long startDay;
    public int forcedPhase;
    // what the Watcher has learned, in seconds
    public int light, dark, mine, home, run, stare, hits;
    public long[] lights = new long[0];

    private static final Type<State> TYPE = new Type<>(State::new, State::read, null);

    public static State get(MinecraftServer server) {
        return server.getOverworld().getPersistentStateManager().getOrCreate(TYPE, "watcher_v2");
    }

    private static State read(NbtCompound n, RegistryWrapper.WrapperLookup lookup) {
        State s = new State();
        s.built = n.getBoolean("built");
        s.hut = BlockPos.fromLong(n.getLong("hut"));
        s.startDay = n.getLong("startDay");
        s.forcedPhase = n.getInt("forced");
        s.light = n.getInt("light"); s.dark = n.getInt("dark"); s.mine = n.getInt("mine");
        s.home = n.getInt("home"); s.run = n.getInt("run"); s.stare = n.getInt("stare"); s.hits = n.getInt("hits");
        s.lights = n.getLongArray("lights");
        return s;
    }

    @Override
    public NbtCompound writeNbt(NbtCompound n, RegistryWrapper.WrapperLookup lookup) {
        n.putBoolean("built", built);
        n.putLong("hut", hut.asLong());
        n.putLong("startDay", startDay);
        n.putInt("forced", forcedPhase);
        n.putInt("light", light); n.putInt("dark", dark); n.putInt("mine", mine);
        n.putInt("home", home); n.putInt("run", run); n.putInt("stare", stare); n.putInt("hits", hits);
        n.putLongArray("lights", lights);
        return n;
    }
}
