package pl.tracers;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.ArrayList;
import java.util.List;

/** Przyblizony szkielet gracza: obrot ciala, glowa, chodzenie, kucanie, machanie reka. */
public class Skeleton {
    private static final double PX = 0.9375 / 16.0; // piksel modelu w blokach

    public static List<Vec3d[]> bones(AbstractClientPlayerEntity p, Vec3d pos, float delta) {
        float bodyYaw = MathHelper.lerpAngleDegrees(delta, p.lastBodyYaw, p.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(delta, p.lastHeadYaw, p.headYaw);
        float pitch = MathHelper.lerp(delta, p.lastPitch, p.getPitch());
        boolean sneak = p.isInSneakingPose();
        boolean flat = p.isInSwimmingPose() || p.isGliding();

        float swingPos = p.limbAnimator.getAnimationProgress(delta) * 0.6662f;
        float speed = Math.min(1f, p.limbAnimator.getAmplitude(delta));
        double rightArm = Math.cos(swingPos + Math.PI) * speed;
        double leftArm = Math.cos(swingPos) * speed;
        double rightLeg = Math.cos(swingPos) * 1.4 * speed;
        double leftLeg = Math.cos(swingPos + Math.PI) * 1.4 * speed;

        if (!p.getMainHandStack().isEmpty()) rightArm = rightArm * 0.5 - Math.PI / 10;
        if (!p.getOffHandStack().isEmpty()) leftArm = leftArm * 0.5 - Math.PI / 10;
        rightArm -= Math.sin(p.getHandSwingProgress(delta) * Math.PI) * 1.2;

        // uklad lokalny: x = lewo gracza, y = gora, z = przod (w pikselach modelu)
        double hipY = 12, hipZ = sneak ? -4 : 0;
        double neckY = sneak ? 20 : 24, neckZ = sneak ? 1 : 0;
        double shoulderY = neckY - 2;

        double[] hip = {0, hipY, hipZ};
        double[] neck = {0, neckY, neckZ};
        double[] shL = {5, shoulderY, neckZ};
        double[] shR = {-5, shoulderY, neckZ};
        double[] hipL = {2, hipY, hipZ};
        double[] hipR = {-2, hipY, hipZ};

        List<double[][]> local = new ArrayList<>();
        local.add(new double[][]{hip, neck});
        local.add(new double[][]{shL, shR});
        local.add(new double[][]{hipL, hipR});
        local.add(new double[][]{shL, limb(shL, leftArm, 10)});
        local.add(new double[][]{shR, limb(shR, rightArm, 10)});
        local.add(new double[][]{hipL, limb(hipL, leftLeg, 12)});
        local.add(new double[][]{hipR, limb(hipR, rightLeg, 12)});

        List<Vec3d[]> out = new ArrayList<>();
        for (double[][] bone : local) {
            out.add(new Vec3d[]{
                    world(pos, bone[0], bodyYaw, flat, pitch),
                    world(pos, bone[1], bodyYaw, flat, pitch)});
        }

        // glowa obraca sie niezaleznie od ciala
        Vec3d neckW = world(pos, neck, bodyYaw, flat, pitch);
        Vec3d look = Vec3d.fromPolar(pitch, headYaw);
        Vec3d up = Vec3d.fromPolar(pitch - 90, headYaw);
        Vec3d top = neckW.add(up.multiply(8 * PX));
        Vec3d mid = neckW.add(up.multiply(4 * PX));
        out.add(new Vec3d[]{neckW, top});
        out.add(new Vec3d[]{mid, mid.add(look.multiply(6 * PX))});
        return out;
    }

    private static double[] limb(double[] start, double angle, double length) {
        return new double[]{start[0], start[1] - Math.cos(angle) * length, start[2] - Math.sin(angle) * length};
    }

    private static Vec3d world(Vec3d origin, double[] l, float yaw, boolean flat, float pitch) {
        double x = l[0], y = l[1], z = l[2];
        if (flat) { // plywanie i elytra: polozenie ciala poziomo
            double a = Math.toRadians(90 + pitch);
            double dy = y - 12;
            double newY = 5 + dy * Math.cos(a) - z * Math.sin(a);
            z = dy * Math.sin(a) + z * Math.cos(a);
            y = newY;
        }
        double rad = Math.toRadians(yaw);
        double sin = Math.sin(rad), cos = Math.cos(rad);
        return origin.add((x * cos - z * sin) * PX, y * PX, (x * sin + z * cos) * PX);
    }
}
