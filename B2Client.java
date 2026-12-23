package com.b2;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.rendering.v1.WorldRenderEvents;
import net.minecraft.client.Minecraft;
import org.lwjgl.glfw.GLFW;

public class B2Client implements ClientModInitializer {
    private static boolean wasDown;
    private static Net.Target target;

    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(B2Mod.B2, PlaneRenderer::new);
        EntityRendererRegistry.register(B2Mod.BOMB, BombRenderer::new);
        ClientPlayNetworking.registerGlobalReceiver(Net.Blast.TYPE, (p, ctx) -> Cloud.add(p.x(), p.y(), p.z()));
        ClientPlayNetworking.registerGlobalReceiver(Net.Target.TYPE, (p, ctx) -> target = p);
        ClientPlayConnectionEvents.DISCONNECT.register((h, mc) -> { Cloud.clear(); target = null; });
        WorldRenderEvents.AFTER_TRANSLUCENT.register(Cloud::render);

        // T drops the bomb while flying. Chat still opens with T when you are not in the plane.
        ClientTickEvents.START_CLIENT_TICK.register(mc -> {
            if (mc.player == null || !(mc.player.getVehicle() instanceof B2Entity)) return;
            while (mc.options.keyChat.consumeClick()) {}
            boolean down = mc.screen == null
                    && InputConstants.isKeyDown(mc.getWindow().getWindow(), GLFW.GLFW_KEY_T);
            if (down && !wasDown) ClientPlayNetworking.send(new Net.Drop());
            wasDown = down;
        });
        ClientTickEvents.END_CLIENT_TICK.register(mc -> { if (!mc.isPaused()) Cloud.tick(); });

        HudRenderCallback.EVENT.register((g, delta) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            int flash = Cloud.flash(mc.player.position());
            if (flash > 0) g.fill(0, 0, g.guiWidth(), g.guiHeight(), flash << 24 | 0xFFF4DC);
            if (!(mc.player.getVehicle() instanceof B2Entity plane)) return;
            g.drawString(mc.font, String.format("X %d  Y %d  Z %d  Speed %.0f m/s",
                    (int) plane.getX(), (int) plane.getY(), (int) plane.getZ(), plane.speed * 20), 8, 8, 0x55FF55);
            if (target != null) {
                double dx = target.x() - plane.getX(), dz = target.z() - plane.getZ();
                double bearing = Math.toDegrees(Math.atan2(-dx, dz));
                int turn = (int) net.minecraft.util.Mth.wrapDegrees(bearing - plane.getYRot());
                g.drawString(mc.font, "Target " + (int) Math.hypot(dx, dz) + " blocks, turn "
                        + (turn < 0 ? "left " : "right ") + Math.abs(turn), 8, 20, 0xFFAA00);
            }
        });
    }
}
