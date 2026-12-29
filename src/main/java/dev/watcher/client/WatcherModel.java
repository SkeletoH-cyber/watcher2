package dev.watcher.client;

import dev.watcher.WatcherEntity;
import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.entity.model.SinglePartEntityModel;
import net.minecraft.util.math.MathHelper;

public class WatcherModel extends SinglePartEntityModel<WatcherEntity> {
    private final ModelPart root, body, torso, head, jaw, armR, armL, foreR, foreL, legR, legL, shinR, shinL,
            hairR, hairL, hairB, hairFR, hairFL;

    public WatcherModel(ModelPart root) {
        this.root = root;
        body = root.getChild("body");
        torso = body.getChild("torso");
        head = torso.getChild("head");
        jaw = head.getChild("jaw");
        armR = torso.getChild("armR");
        armL = torso.getChild("armL");
        foreR = armR.getChild("fore");
        foreL = armL.getChild("fore");
        legR = root.getChild("legR");
        legL = root.getChild("legL");
        shinR = legR.getChild("shin");
        shinL = legL.getChild("shin");
        hairR = head.getChild("hairR");
        hairL = head.getChild("hairL");
        hairB = head.getChild("hairB");
        hairFR = head.getChild("hairFR");
        hairFL = head.getChild("hairFL");
    }

    private static ModelPartBuilder box(int u, int v, float x, float y, float z, int w, int h, int d) {
        return ModelPartBuilder.create().uv(u, v).cuboid(x, y, z, w, h, d);
    }

    public static TexturedModelData texturedData() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        ModelPartData body = root.addChild("body", box(44, 20, -3.5f, -3, -2, 7, 4, 4), ModelTransform.pivot(0, -2, 0));
        ModelPartData torso = body.addChild("torso", box(28, 20, -2, -5, -1.5f, 4, 5, 3), ModelTransform.pivot(0, -3, 0));
        torso.addChild("chest", box(0, 20, -4.5f, -13, -2, 9, 13, 4), ModelTransform.pivot(0, -4, 0));
        ModelPartData head = torso.addChild("head", box(0, 0, -4.5f, -11, -3, 9, 11, 7), ModelTransform.pivot(0, -17, -1));
        head.addChild("face", box(34, 0, -5, -12, -4.2f, 10, 13, 1), ModelTransform.NONE);
        head.addChild("mouth", box(78, 0, -4, -1, -3.4f, 8, 6, 0), ModelTransform.NONE);
        head.addChild("jaw", box(58, 0, -4, 0, -1, 8, 3, 1), ModelTransform.pivot(0, 1, -3));
        head.addChild("hairR", box(0, 64, -2.5f, 0, 0, 5, 24, 0), ModelTransform.of(-5.2f, -12, 0, 0, 1.5708f, 0));
        head.addChild("hairL", box(0, 64, -2.5f, 0, 0, 5, 24, 0), ModelTransform.of(5.2f, -12, 0, 0, 1.5708f, 0));
        head.addChild("hairB", box(12, 64, -4.5f, 0, 0, 9, 24, 0), ModelTransform.pivot(0, -11.5f, 4.3f));
        head.addChild("hairFR", box(32, 64, -1.5f, 0, 0, 3, 20, 0), ModelTransform.pivot(-4.6f, -11.5f, -4.5f));
        head.addChild("hairFL", box(32, 64, -1.5f, 0, 0, 3, 20, 0), ModelTransform.pivot(4.6f, -11.5f, -4.5f));
        for (int side : new int[]{-1, 1}) {
            ModelPartData arm = torso.addChild(side < 0 ? "armR" : "armL", box(0, 40, -1, -1, -1, 2, 15, 2),
                    ModelTransform.pivot(side * 5.5f, -15, 0));
            ModelPartData fore = arm.addChild("fore", box(10, 40, -1, 0, -1, 2, 16, 2), ModelTransform.pivot(0, 14, 0));
            for (int i = 0; i < 4; i++)
                fore.addChild("claw" + i, box(20, 40, -0.5f, 0, -0.5f, 1, 9, 1),
                        ModelTransform.of((i - 1.5f) * 0.6f, 15.5f, 0, -0.2f, 0, -(i - 1.5f) * 0.16f));
            ModelPartData leg = root.addChild(side < 0 ? "legR" : "legL", box(26, 40, -1.5f, 0, -1.5f, 3, 13, 3),
                    ModelTransform.pivot(side * 2.5f, -2, 0));
            leg.addChild("shin", box(40, 40, -1.5f, 0, -1.5f, 3, 13, 3), ModelTransform.pivot(0, 13, 0));
        }
        return TexturedModelData.of(data, 128, 128);
    }

    @Override
    public ModelPart getPart() { return root; }

    @Override
    public void setAngles(WatcherEntity e, float limb, float speed, float age, float headYaw, float headPitch) {
        root.traverse().forEach(ModelPart::resetTransform);
        float delta = age - e.age;
        float[] b = new float[5];
        for (int i = 0; i < 5; i++) b[i] = MathHelper.lerp(delta, e.lastBlend[i], e.blend[i]);
        float peek = b[WatcherEntity.PEEK], creep = b[WatcherEntity.CREEP], chase = b[WatcherEntity.CHASE], roar = b[WatcherEntity.ROAR];
        float breath = MathHelper.sin(age * 0.07f);
        float walk = Math.min(speed, 1f);
        float cycle = limb * (0.55f + chase * 0.2f);
        float s = MathHelper.sin(cycle), c = MathHelper.cos(cycle);

        head.yaw = headYaw * MathHelper.RADIANS_PER_DEGREE;
        head.pitch = headPitch * MathHelper.RADIANS_PER_DEGREE;

        // breathing and hanging arms
        torso.pitch = 0.12f + breath * 0.025f;
        torso.yaw = s * walk * 0.12f;
        armR.roll = 0.08f + breath * 0.03f;
        armL.roll = -armR.roll;
        armR.pitch = -0.1f + s * walk * 0.6f;
        armL.pitch = -0.1f - s * walk * 0.6f;
        foreR.pitch = -0.2f - Math.max(0, c) * walk * 0.4f;
        foreL.pitch = -0.2f - Math.max(0, -c) * walk * 0.4f;
        jaw.pitch = 0.08f + Math.max(0, breath) * 0.06f;

        // sudden head twitch every few seconds
        float t = age % 137f;
        if (t < 8) head.roll = MathHelper.sin(t * 2.4f) * 0.35f * (1 - t / 8f);

        // peek: lean sideways and tilt the head
        torso.roll = peek * 0.35f;
        head.roll += peek * 0.55f;
        armR.roll += peek * 0.25f;

        // creep: hunched, knees bent, claws forward
        torso.pitch += creep * 0.6f;
        head.pitch -= creep * 0.55f;
        armR.pitch += creep * -0.9f;
        armL.pitch += creep * -0.9f;
        foreR.pitch -= creep * 0.5f;
        foreL.pitch -= creep * 0.5f;

        // chase: thrown forward, arms reaching, jaw wide
        torso.pitch += chase * 0.75f;
        head.pitch -= chase * 0.7f;
        head.roll += chase * MathHelper.sin(age * 1.7f) * 0.15f;
        jaw.pitch += chase * 0.7f;
        armR.pitch += chase * (-1.9f + s * 0.8f);
        armL.pitch += chase * (-1.9f - s * 0.8f);

        // roar: chest up, arms spread, shaking
        float shake = MathHelper.sin(age * 2.9f) * 0.06f * roar;
        torso.pitch -= roar * 0.3f - shake;
        head.pitch -= roar * 0.6f;
        head.yaw += shake * 2;
        jaw.pitch += roar * 1.0f;
        armR.roll += roar * 1.1f;
        armL.roll -= roar * 1.1f;
        foreR.pitch -= roar * 0.8f;
        foreL.pitch -= roar * 0.8f;

        // hair hangs toward the ground and drifts
        float lean = torso.pitch + head.pitch;
        float drift = MathHelper.sin(age * 0.05f) * 0.04f + s * walk * 0.08f;
        hairB.pitch = Math.max(0, -lean) + drift + chase * 0.3f;
        hairFR.pitch = Math.min(0, -lean * 0.8f) + drift;
        hairFL.pitch = hairFR.pitch;
        hairFR.roll = 0.03f + drift;
        hairFL.roll = -0.03f + drift;
        hairR.roll = drift * 1.5f;
        hairL.roll = -drift * 1.5f;

        // legs with knees, body drops so the feet stay on the ground
        float bend = creep * 0.75f + chase * 0.45f;
        float stride = walk * (0.6f + chase * 0.35f);
        legR.pitch = -bend + s * stride;
        legL.pitch = -bend - s * stride;
        shinR.pitch = bend * 1.9f + Math.max(0, c) * stride;
        shinL.pitch = bend * 1.9f + Math.max(0, -c) * stride;
        float drop = 26f - 13f * (MathHelper.cos(bend) + MathHelper.cos(bend * 0.9f));
        float bob = drop + Math.abs(c) * walk * 1.2f;
        body.pivotY += bob;
        legR.pivotY += drop;
        legL.pivotY += drop;

        // claw strike: wind up, then slam
        if (handSwingProgress > 0) {
            float p = handSwingProgress;
            float hit = p < 0.35f ? -2.7f * (p / 0.35f) : -2.7f + 2.9f * MathHelper.sin((p - 0.35f) / 0.65f * MathHelper.HALF_PI);
            armR.pitch = hit;
            armL.pitch = hit * 0.7f;
            torso.pitch += MathHelper.sin(p * MathHelper.PI) * 0.35f;
        }
    }
}
