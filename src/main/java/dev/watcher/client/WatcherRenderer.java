package dev.watcher.client;

import dev.watcher.Watcher;
import dev.watcher.WatcherEntity;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.client.render.entity.feature.EyesFeatureRenderer;
import net.minecraft.util.Identifier;

public class WatcherRenderer extends MobEntityRenderer<WatcherEntity, WatcherModel> {
    private static final Identifier SKIN = Watcher.id("textures/entity/watcher.png");
    private static final RenderLayer EYES = RenderLayer.getEyes(Watcher.id("textures/entity/eyes.png"));

    public WatcherRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new WatcherModel(ctx.getPart(WatcherClient.LAYER)), 0.6f);
        addFeature(new GhostFeature(this));
        addFeature(new EyesFeatureRenderer<WatcherEntity, WatcherModel>(this) {
            @Override public RenderLayer getEyesTexture() { return EYES; }
        });
    }

    @Override
    public Identifier getTexture(WatcherEntity entity) { return SKIN; }
}
