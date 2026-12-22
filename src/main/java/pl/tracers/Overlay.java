package pl.tracers;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.RenderTickCounter;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Rzutuje pozycje 3D na ekran i rysuje wszystko w 2D, wiec widac tez przez sciany. */
public class Overlay {
    private static final Matrix4f view = new Matrix4f();
    private static final Matrix4f projection = new Matrix4f();
    private static Vec3d camera = Vec3d.ZERO;
    private static boolean ready = false;

    public static void capture(Camera cam, Matrix4f positionMatrix, Matrix4f projectionMatrix) {
        view.set(positionMatrix);
        projection.set(projectionMatrix);
        camera = cam.getCameraPos();
        ready = true;
    }

    public static void render(DrawContext draw, RenderTickCounter counter) {
        MinecraftClient mc = MinecraftClient.getInstance();
        Config cfg = TracersMod.config;
        if (!cfg.enabled || !ready || mc.world == null || mc.player == null || mc.options.hudHidden) return;

        float delta = counter.getTickProgress(false);
        List<AbstractClientPlayerEntity> players = new ArrayList<>();
        for (AbstractClientPlayerEntity p : mc.world.getPlayers()) {
            if (p == mc.player || p.isSpectator() || !p.isAlive()) continue;
            if (mc.player.distanceTo(p) > cfg.range) continue;
            players.add(p);
        }
        // najpierw dalecy, zeby bliscy byli na wierzchu
        players.sort(Comparator.comparingDouble((AbstractClientPlayerEntity p) -> mc.player.distanceTo(p)).reversed());

        int w = draw.getScaledWindowWidth();
        int h = draw.getScaledWindowHeight();

        for (AbstractClientPlayerEntity p : players) {
            Vec3d pos = p.getLerpedPos(delta);
            if (cfg.skeleton) {
                for (Vec3d[] bone : Skeleton.bones(p, pos, delta)) line3d(draw, bone[0], bone[1], cfg);
            }
            if (cfg.tracers) tracer(draw, pos.add(0, p.getHeight() / 2, 0), w, h, cfg);
        }

        if (cfg.compass) compass(draw, mc, players, delta, w, cfg);

        if (!cfg.panel) return;
        for (AbstractClientPlayerEntity p : players) {
            Vec3d head = p.getLerpedPos(delta).add(0, p.getHeight() + cfg.height, 0);
            Vector4f c = toClip(head);
            if (c.w <= 0.05f) continue;
            float x = screenX(c, w);
            float y = screenY(c, h);
            if (x < -100 || x > w + 100 || y < -100 || y > h + 100) continue;

            draw.createNewRootLayer(); // blizszy pasek przykrywa dalszy razem z itemami
            draw.getMatrices().pushMatrix();
            draw.getMatrices().translate(x, y);
            draw.getMatrices().scale(cfg.scale, cfg.scale);
            Panel.draw(draw, p, mc.player.distanceTo(p));
            draw.getMatrices().popMatrix();
        }
    }

    /** Maly pasek na gorze: srodek = przed toba, brzegi = za plecami. Lista jest od najdalszego. */
    private static void compass(DrawContext draw, MinecraftClient mc, List<AbstractClientPlayerEntity> players,
                                float delta, int screenWidth, Config cfg) {
        if (players.isEmpty()) return;
        int half = 80;
        Vec3d me = mc.player.getLerpedPos(delta);

        draw.getMatrices().pushMatrix();
        draw.getMatrices().translate(screenWidth / 2f, 6);
        draw.getMatrices().scale(cfg.compassScale, cfg.compassScale);
        draw.fill(-half - 3, 0, half + 3, 10, (cfg.bgAlpha << 24) | cfg.bgColor);
        draw.fill(0, 0, 1, 3, 0xFFAAAAAA);

        String nearest = "";
        for (AbstractClientPlayerEntity p : players) {
            Vec3d d = p.getLerpedPos(delta).subtract(me);
            float yawTo = (float) Math.toDegrees(Math.atan2(-d.x, d.z));
            float rel = MathHelper.wrapDegrees(yawTo - mc.player.getYaw(delta));
            int x = Math.round(rel / 180f * half);
            draw.fill(x - 1, 2, x + 2, 9, 0xFF000000 | cfg.tracerColor);

            String side = Math.abs(rel) < 20 ? "przed toba" : Math.abs(rel) > 150 ? "za toba"
                    : rel > 0 ? "w prawo" : "w lewo";
            int up = (int) Math.round(d.y);
            nearest = p.getName().getString() + " " + Math.round(mc.player.distanceTo(p)) + "m, " + side
                    + (up > 2 ? ", wyzej" : up < -2 ? ", nizej" : "");
        }
        draw.drawCenteredTextWithShadow(mc.textRenderer, nearest, 0, 13, 0xFF000000 | cfg.textColor);
        draw.getMatrices().popMatrix();
    }

    private static Vector4f toClip(Vec3d p) {
        Vector4f v = new Vector4f((float) (p.x - camera.x), (float) (p.y - camera.y), (float) (p.z - camera.z), 1);
        view.transform(v);
        projection.transform(v);
        return v;
    }

    private static float screenX(Vector4f c, int w) {
        return (c.x / c.w + 1) * 0.5f * w;
    }

    private static float screenY(Vector4f c, int h) {
        return (1 - c.y / c.w) * 0.5f * h;
    }

    private static void line3d(DrawContext draw, Vec3d a, Vec3d b, Config cfg) {
        Vector4f ca = toClip(a);
        Vector4f cb = toClip(b);
        float near = 0.05f;
        if (ca.w < near && cb.w < near) return;
        // przytnij odcinek, ktory przechodzi za kamere
        if (ca.w < near) ca.lerp(cb, (near - ca.w) / (cb.w - ca.w));
        if (cb.w < near) cb.lerp(ca, (near - cb.w) / (ca.w - cb.w));
        int w = draw.getScaledWindowWidth();
        int h = draw.getScaledWindowHeight();
        line(draw, screenX(ca, w), screenY(ca, h), screenX(cb, w), screenY(cb, h),
                cfg.lineWidth, 0xFF000000 | cfg.skeletonColor);
    }

    private static void tracer(DrawContext draw, Vec3d target, int w, int h, Config cfg) {
        Vector4f c = toClip(target);
        float x, y;
        if (c.w > 0.05f) {
            x = screenX(c, w);
            y = screenY(c, h);
        } else {
            // cel za plecami: linia w strone krawedzi ekranu
            float dx = c.x, dy = -c.y;
            float len = (float) Math.hypot(dx, dy);
            if (len < 1e-4f) { dx = 0; dy = 1; len = 1; }
            x = w / 2f + dx / len * (w + h);
            y = h / 2f + dy / len * (w + h);
        }
        line(draw, w / 2f, h / 2f, x, y, cfg.lineWidth, 0xFF000000 | cfg.tracerColor);
    }

    private static void line(DrawContext draw, float x1, float y1, float x2, float y2, float width, int color) {
        float dx = x2 - x1, dy = y2 - y1;
        float len = (float) Math.hypot(dx, dy);
        if (len < 0.5f || len > 20000) return;
        draw.getMatrices().pushMatrix();
        draw.getMatrices().translate(x1, y1);
        draw.getMatrices().rotate((float) Math.atan2(dy, dx));
        draw.getMatrices().translate(0, -width / 2);
        draw.getMatrices().scale(len, width);
        draw.fill(0, 0, 1, 1, color);
        draw.getMatrices().popMatrix();
    }
}
