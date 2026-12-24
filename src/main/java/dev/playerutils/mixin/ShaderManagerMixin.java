package dev.playerutils.mixin;

import dev.playerutils.PlayerUtilsClient;
import dev.playerutils.feature.GlowManager;
import net.minecraft.client.renderer.ShaderManager;
import net.minecraft.resources.Identifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(ShaderManager.class)
public abstract class ShaderManagerMixin {
    /**
     * Tauscht für dickere Outlines die Post-Effect-Kette aus. Bei Dicke 1 bleibt alles Vanilla
     * (inklusive Resourcepacks). require = 0: schlägt der Hook fehl, fehlt nur die Dicke-Option.
     */
    @ModifyVariable(method = "getPostChain", at = @At("HEAD"), argsOnly = true, require = 0)
    private Identifier playerutils$thickness(Identifier id) {
        int thickness = GlowManager.thickness();
        if (thickness > 1 && "minecraft".equals(id.getNamespace()) && "entity_outline".equals(id.getPath())) {
            return PlayerUtilsClient.id("entity_outline_" + thickness);
        }
        return id;
    }
}
