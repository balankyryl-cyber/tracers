package pl.tracers.mixin;

import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.WorldRenderer;
import org.joml.Matrix4f;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.tracers.Overlay;

/** Zapamietuje macierze kamery, zeby narysowac nakladke w 2D. */
@Mixin(WorldRenderer.class)
public class WorldRendererMixin {
    @Inject(method = "render", at = @At("HEAD"))
    private void tracers$capture(CallbackInfo ci,
                                 @Local(argsOnly = true) Camera camera,
                                 @Local(argsOnly = true, ordinal = 0) Matrix4f positionMatrix,
                                 @Local(argsOnly = true, ordinal = 1) Matrix4f projectionMatrix) {
        Overlay.capture(camera, positionMatrix, projectionMatrix);
    }
}
