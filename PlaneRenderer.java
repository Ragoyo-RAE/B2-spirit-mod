package com.b2;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Flying wing with the sawtooth back edge. */
class PlaneRenderer extends EntityRenderer<B2Entity> {
    // right half outline, x and z, from nose to middle of the tail
    private static final float[][] HALF = {{0, 8}, {13, -1}, {11.5f, -2.8f}, {7.5f, -0.5f}, {4, -3.8f}, {0, -1.5f}};

    PlaneRenderer(EntityRendererProvider.Context context) { super(context); }

    @Override
    public void render(B2Entity plane, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(-plane.getViewYRot(partial)));
        pose.mulPose(Axis.XP.rotationDegrees(plane.getViewXRot(partial)));
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        float[] hump = {0, 1.3f, 1}, belly = {0, -0.4f, 1};
        for (int side = -1; side <= 1; side += 2) {
            for (int i = 0; i < HALF.length - 1; i++) {
                float[] a = {HALF[i][0] * side, 0.25f, HALF[i][1]};
                float[] b = {HALF[i + 1][0] * side, 0.25f, HALF[i + 1][1]};
                Shapes.quad(vc, pose, 42 + i * 3 + side * 3, hump, a, b, b);
                Shapes.quad(vc, pose, 24 + i * 2, belly, a, b, b);
            }
        }
        // cockpit windows
        Shapes.quad(vc, pose, 12, new float[]{-0.8f, 1.02f, 3.2f}, new float[]{0.8f, 1.02f, 3.2f},
                new float[]{0.4f, 0.9f, 4.4f}, new float[]{-0.4f, 0.9f, 4.4f});
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(B2Entity e) {
        return ResourceLocation.fromNamespaceAndPath("b2bomber", "textures/puff.png");
    }
}
