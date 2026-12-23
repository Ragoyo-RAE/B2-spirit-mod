package com.b2;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

/** Fat, round bomb with a square tail. */
class BombRenderer extends EntityRenderer<BombEntity> {
    BombRenderer(EntityRendererProvider.Context context) { super(context); }

    private static float[] point(int ring, int side) {
        double v = Math.PI * ring / 8, a = Math.PI * 2 * side / 12;
        float r = (float) Math.sin(v) * 0.9f;
        return new float[]{(float) Math.cos(a) * r, 0.9f - (float) Math.cos(v) * 1.2f, (float) Math.sin(a) * r};
    }

    @Override
    public void render(BombEntity bomb, float yaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        VertexConsumer vc = buffers.getBuffer(RenderType.debugQuads());
        for (int ring = 0; ring < 8; ring++) {
            for (int s = 0; s < 12; s++) {
                Shapes.quad(vc, pose, 55 + s * 3 + ring * 3, point(ring, s), point(ring + 1, s),
                        point(ring + 1, s + 1), point(ring, s + 1));
            }
        }
        float[][] c = {{-0.6f, -0.6f}, {0.6f, -0.6f}, {0.6f, 0.6f}, {-0.6f, 0.6f}};
        for (int i = 0; i < 4; i++) {
            float[] p = c[i], q = c[(i + 1) % 4];
            Shapes.quad(vc, pose, 45 + i * 8, new float[]{p[0], 1.9f, p[1]}, new float[]{q[0], 1.9f, q[1]},
                    new float[]{q[0], 2.6f, q[1]}, new float[]{p[0], 2.6f, p[1]});
        }
    }

    @Override
    public ResourceLocation getTextureLocation(BombEntity e) {
        return ResourceLocation.fromNamespaceAndPath("b2bomber", "textures/puff.png");
    }
}
