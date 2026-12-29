package dev.watcher.client;

import dev.watcher.Watcher;
import dev.watcher.WatcherEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/** Trembling after-images while it is chasing or screaming. */
public class GhostFeature extends FeatureRenderer<WatcherEntity, WatcherModel> {
    public GhostFeature(FeatureRendererContext<WatcherEntity, WatcherModel> ctx) { super(ctx); }

    @Override
    public void render(MatrixStack m, VertexConsumerProvider buffers, int light, WatcherEntity e, float limbAngle, float limbDistance,
                       float tickDelta, float age, float headYaw, float headPitch) {
        float power = Math.max(e.blend[WatcherEntity.CHASE], e.blend[WatcherEntity.ROAR]);
        if (power < 0.05f) return;
        var layer = buffers.getBuffer(RenderLayer.getEntityTranslucent(Watcher.id("textures/entity/watcher.png")));
        int color = ((int) (70 * power) << 24) | 0xFFFFFF;
        for (int side = -1; side <= 1; side += 2) {
            m.push();
            m.translate(side * (0.22f + MathHelper.sin(age * 1.9f) * 0.08f), 0, 0.12f);
            getContextModel().render(m, layer, light, OverlayTexture.DEFAULT_UV, color);
            m.pop();
        }
    }
}
