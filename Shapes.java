package com.b2;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import org.joml.Matrix4f;

final class Shapes {
    static void quad(VertexConsumer vc, PoseStack pose, int shade, float[] a, float[] b, float[] c, float[] d) {
        Matrix4f m = pose.last().pose();
        for (float[] p : new float[][]{a, b, c, d}) {
            vc.addVertex(m, p[0], p[1], p[2]).setColor(shade, shade, shade + 6, 255);
        }
    }
}
