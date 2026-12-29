package dev.watcher.mixin;

import dev.watcher.Watcher;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.util.Hand;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** First person animation for torches and lanterns: raise, ignite, sway. */
@Mixin(HeldItemRenderer.class)
public class HeldItemMixin {
    @Unique private final Item[] watcher$item = new Item[2];
    @Unique private final float[] watcher$since = new float[2];

    @Inject(method = "renderFirstPersonItem", at = @At("HEAD"))
    private void watcher$before(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swing,
                                ItemStack stack, float equip, MatrixStack m, VertexConsumerProvider buffers, int light, CallbackInfo ci) {
        m.push();
        int h = hand == Hand.MAIN_HAND ? 0 : 1;
        float now = player.age + tickDelta;
        boolean lantern = stack.isOf(Items.LANTERN);
        if (!lantern && !stack.isOf(Items.TORCH)) { watcher$item[h] = null; return; }
        if (watcher$item[h] != stack.getItem() || now < watcher$since[h]) {
            watcher$item[h] = stack.getItem();
            watcher$since[h] = now;
            player.getWorld().playSound(player.getX(), player.getY(), player.getZ(), Watcher.IGNITE, SoundCategory.PLAYERS, 0.7f, 1f, false);
        }
        float t = now - watcher$since[h];
        float side = h == 0 ? 1 : -1;
        float raise = MathHelper.clamp(t / 14f, 0, 1);
        float ease = 1 - (1 - raise) * (1 - raise) * (1 - raise);
        // rotate around the hand, not around the camera
        m.translate(side * 0.56f, -0.52f, -0.72f);
        m.translate(0, -0.45f * (1 - ease), 0);
        m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(-35 * (1 - ease)));
        // strike: a quick jerk, then a flicker while the flame catches
        if (t > 8 && t < 28) {
            float k = 1 - (t - 8) / 20f;
            m.translate(MathHelper.sin(t * 2.6f) * 0.02f * k, MathHelper.sin(t * 3.7f) * 0.015f * k, 0);
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * MathHelper.sin(t * 1.4f) * 9 * k));
        }
        float walk = player.limbAnimator.getSpeed(tickDelta);
        float swayZ = MathHelper.sin(now * (lantern ? 0.11f : 0.08f)) * (lantern ? 3f : 1.2f)
                + MathHelper.sin(now * 0.45f) * walk * (lantern ? 9 : 3);
        m.translate(0, MathHelper.sin(now * 0.09f) * 0.012f, 0);
        m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(swayZ * side));
        m.translate(-side * 0.56f, 0.52f, 0.72f);
    }

    @Inject(method = "renderFirstPersonItem", at = @At("RETURN"))
    private void watcher$after(AbstractClientPlayerEntity player, float tickDelta, float pitch, Hand hand, float swing,
                               ItemStack stack, float equip, MatrixStack m, VertexConsumerProvider buffers, int light, CallbackInfo ci) {
        m.pop();
    }
}
