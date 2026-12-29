package dev.watcher.client;

import dev.watcher.Config;
import dev.watcher.Watcher;
import dev.watcher.WatcherEntity;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import java.util.Random;
import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.client.render.entity.model.EntityModelLayer;

public class WatcherClient implements ClientModInitializer {
    public static final EntityModelLayer LAYER = new EntityModelLayer(Watcher.id("watcher"), "main");
    private static float fear, gloom;

    @Override
    public void onInitializeClient() {
        EntityModelLayerRegistry.registerModelLayer(LAYER, WatcherModel::texturedData);
        EntityRendererRegistry.register(Watcher.ENTITY, WatcherRenderer::new);
        HudRenderCallback.EVENT.register((ctx, counter) -> {
            MinecraftClient mc = MinecraftClient.getInstance();
            if (mc.world == null || mc.player == null) return;
            int width = ctx.getScaledWindowWidth(), height = ctx.getScaledWindowHeight();

            // the deeper into the forest, the darker; fades back in after the return
            float want = 0;
            if (mc.world.getRegistryKey() == Watcher.FOREST && !mc.player.isCreative() && !mc.player.isSpectator()) {
                double dx = mc.player.getX() - 0.5, dz = mc.player.getZ() - 0.5;
                want = MathHelper.clamp(((float) Math.sqrt(dx * dx + dz * dz) - (Config.forestRadius - 20)) / 18f, 0, 1);
            }
            gloom += (want - gloom) * 0.04f;
            if (gloom > 0.01f) ctx.fill(0, 0, width, height, (int) (255 * gloom) << 24);

            if (!Config.screenEffects) return;
            float target = 0;
            for (var e : mc.world.getEntities()) {
                if (e instanceof WatcherEntity w && w.distanceTo(mc.player) < 24) {
                    float near = 1f - w.distanceTo(mc.player) / 24f;
                    target = Math.max(target, w.poseId() == WatcherEntity.CHASE ? 0.5f + near * 0.5f : near * 0.5f);
                }
            }
            fear += (target - fear) * 0.04f;
            if (fear < 0.02f) return;
            int dark = (int) (230 * fear) << 24;
            ctx.fillGradient(0, 0, width, height / 3, dark, 0);
            ctx.fillGradient(0, height * 2 / 3, width, height, 0, dark);
            // film grain
            Random grain = new Random(System.currentTimeMillis() / 60);
            for (int i = 0; i < (int) (500 * fear); i++) {
                int x = grain.nextInt(width), y = grain.nextInt(height);
                ctx.fill(x, y, x + 1, y + 1, grain.nextBoolean() ? 0x30FFFFFF : 0x50000000);
            }
            if (fear < 0.45f) return;
            // red cracks creeping in from the edges
            Random crack = new Random(7);
            int color = ((int) (200 * MathHelper.clamp((fear - 0.45f) * 2, 0, 1)) << 24) | 0x6E0A0A;
            for (int i = 0; i < 18; i++) {
                boolean horizontal = i % 2 == 0;
                int x = horizontal ? crack.nextInt(width) : (i % 4 == 1 ? 0 : width - 1);
                int y = horizontal ? (i % 4 == 0 ? 0 : height - 1) : crack.nextInt(height);
                for (int step = 0; step < 40 * fear; step++) {
                    ctx.fill(x, y, x + 2, y + 1, color);
                    x += horizontal ? crack.nextInt(5) - 2 : (i % 4 == 1 ? 1 : -1);
                    y += horizontal ? (i % 4 == 0 ? 1 : -1) : crack.nextInt(5) - 2;
                }
            }
        });
    }
}
