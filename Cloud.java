package com.b2;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.*;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderContext;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.*;

/** Mushroom cloud built from thousands of soft puffs: fireball, stem, rolling cap, ground surge. */
final class Cloud {
    private static final ResourceLocation PUFF = ResourceLocation.fromNamespaceAndPath("b2bomber", "textures/puff.png");
    private static final int LIFE = 1600;

    private static final class Blast {
        double x, y, z;
        int age;
    }

    private record Puff(float x, float y, float z, float size, int r, int g, int b, int a, float dist) {}

    private static final List<Blast> BLASTS = new ArrayList<>();

    static void add(double x, double y, double z) {
        Blast b = new Blast();
        b.x = x; b.y = y; b.z = z;
        BLASTS.add(b);
    }

    static void clear() { BLASTS.clear(); }

    static void tick() { BLASTS.removeIf(b -> ++b.age > LIFE); }

    static int flash(Vec3 from) {
        int a = 0;
        for (Blast b : BLASTS) {
            if (b.age < 30 && from.distanceTo(new Vec3(b.x, b.y, b.z)) < 300) a = Math.max(a, 230 - b.age * 7);
        }
        return a;
    }

    private static float rand(int i, int salt) {
        int h = i * 374761393 + salt * 668265263;
        h = (h ^ (h >>> 13)) * 1274126177;
        return ((h ^ (h >>> 16)) & 0xFFFF) / 65535f;
    }

    /** heat 1 = glowing fire, 0 = grey smoke. lit brightens the tops so it looks solid. */
    private static void puff(List<Puff> out, float x, float y, float z, float size, float heat, float lit, float alpha) {
        if (alpha < 0.02f) return;
        float smoke = 60 + lit * 110;
        heat = Mth.clamp(heat, 0, 1);
        out.add(new Puff(x, y, z, size,
                (int) Mth.lerp(heat, smoke, 255),
                (int) Mth.lerp(heat, smoke * 0.93f, 90 + lit * 140),
                (int) Mth.lerp(heat, smoke * 0.87f, 20 + lit * 60),
                (int) (alpha * 255), x * x + y * y + z * z));
    }

    static void render(WorldRenderContext ctx) {
        if (BLASTS.isEmpty()) return;
        Vec3 cam = ctx.camera().getPosition();
        float partial = ctx.tickCounter().getGameTimeDeltaPartialTick(false);
        List<Puff> puffs = new ArrayList<>();
        for (Blast blast : BLASTS) {
            float age = blast.age + partial;
            float ox = (float) (blast.x - cam.x), oy = (float) (blast.y - cam.y), oz = (float) (blast.z - cam.z);
            float rise = 1 - (float) Math.exp(-age / 220f);
            float high = 8 + 80 * rise;
            float fade = Mth.clamp((LIFE - age) / 400f, 0, 1);
            float heat = 1 - age / 260f;
            float ring = 6 + 22 * rise, tube = 5 + 9 * rise;

            // cap: a doughnut that rolls outwards over the top
            for (int i = 0; i < 1600; i++) {
                float a = rand(i, 1) * Mth.TWO_PI;
                float roll = rand(i, 2) * Mth.TWO_PI + age * 0.025f;
                float depth = 0.55f + 0.45f * rand(i, 3);
                float r = ring + Mth.cos(roll) * tube * depth;
                float up = Mth.sin(roll) * tube * depth;
                puff(puffs, ox + Mth.cos(a) * r, oy + high + up, oz + Mth.sin(a) * r,
                        2 + rand(i, 4) * 3 + rise * 2, heat + 0.3f * rand(i, 5) - up / tube * 0.2f,
                        0.5f + 0.5f * up / tube, 0.75f * fade);
            }
            // glowing middle of the cap
            for (int i = 0; i < 300; i++) {
                float a = rand(i, 6) * Mth.TWO_PI, r = Mth.sqrt(rand(i, 7)) * ring;
                float up = rand(i, 8) * tube * (1 - r / ring * 0.5f);
                puff(puffs, ox + Mth.cos(a) * r, oy + high + up, oz + Mth.sin(a) * r,
                        3 + tube * 0.3f, heat + 0.2f, 0.4f + up / tube * 0.6f, 0.8f * fade);
            }
            // stem, sucked upwards
            for (int i = 0; i < 700; i++) {
                float h = (rand(i, 9) + age * 0.004f) % 1f;
                float width = (3 + 5 * rise) * (1 + (1 - h) * (1 - h) * 1.8f);
                float a = rand(i, 10) * Mth.TWO_PI + age * 0.01f;
                float r = width * (0.4f + 0.6f * rand(i, 11));
                puff(puffs, ox + Mth.cos(a) * r, oy + h * high, oz + Mth.sin(a) * r,
                        2 + width * 0.25f, heat - 0.2f + h * 0.2f, 0.2f + 0.4f * h, 0.75f * fade);
            }
            // dust rolling out along the ground
            float wave = 60 * (1 - (float) Math.exp(-age / 50f));
            for (int i = 0; i < 500; i++) {
                float a = rand(i, 12) * Mth.TWO_PI, r = wave * (0.75f + 0.3f * rand(i, 13));
                puff(puffs, ox + Mth.cos(a) * r, oy + rand(i, 14) * 5, oz + Mth.sin(a) * r,
                        2.5f + age * 0.01f, 0, 0.6f, 0.55f * fade * Mth.clamp(1 - age / 600f, 0, 1));
            }
        }
        if (puffs.isEmpty()) return;
        puffs.sort((p, q) -> Float.compare(q.dist, p.dist));

        Vector3f right = new Vector3f(1, 0, 0).rotate(ctx.camera().rotation());
        Vector3f up = new Vector3f(0, 1, 0).rotate(ctx.camera().rotation());
        Matrix4f m = ctx.matrixStack().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        RenderSystem.depthMask(false);
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionTexColorShader);
        RenderSystem.setShaderTexture(0, PUFF);
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.QUADS, DefaultVertexFormat.POSITION_TEX_COLOR);
        for (Puff p : puffs) {
            corner(b, m, p, right, up, -1, -1);
            corner(b, m, p, right, up, -1, 1);
            corner(b, m, p, right, up, 1, 1);
            corner(b, m, p, right, up, 1, -1);
        }
        BufferUploader.drawWithShader(b.buildOrThrow());
        RenderSystem.enableCull();
        RenderSystem.depthMask(true);
        RenderSystem.disableBlend();
    }

    private static void corner(BufferBuilder b, Matrix4f m, Puff p, Vector3f r, Vector3f u, int sr, int su) {
        b.addVertex(m, p.x + (r.x * sr + u.x * su) * p.size, p.y + (r.y * sr + u.y * su) * p.size,
                        p.z + (r.z * sr + u.z * su) * p.size)
                .setUv((sr + 1) / 2f, (1 - su) / 2f)
                .setColor(p.r, p.g, p.b, p.a);
    }
}
