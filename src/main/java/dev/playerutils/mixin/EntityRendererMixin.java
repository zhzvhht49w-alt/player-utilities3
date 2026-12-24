package dev.playerutils.mixin;

import dev.playerutils.feature.GlowManager;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.state.EntityRenderState;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(EntityRenderer.class)
public abstract class EntityRendererMixin {
    @Inject(method = "extractRenderState", at = @At("TAIL"))
    private void playerutils$outlineColor(Entity entity, EntityRenderState state, float partialTick, CallbackInfo ci) {
        int color = GlowManager.overrideColor(entity);
        if (color != 0) state.outlineColor = color;
    }
}
