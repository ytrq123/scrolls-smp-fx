package dev.scrollsmp.fx.mc.mixin;

import dev.scrollsmp.fx.mc.render.FxTitle;
import net.minecraft.client.gui.Gui;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
abstract class GuiMixin {
    @Inject(method = "setTitle", at = @At("HEAD"), cancellable = true, require = 0)
    private void scrollsfx$title(Component title, CallbackInfo ci) {
        if (FxTitle.holdBack(title)) {
            ci.cancel();
        }
    }

    @Inject(method = "setSubtitle", at = @At("HEAD"), require = 0)
    private void scrollsfx$subtitle(Component subtitle, CallbackInfo ci) {
        FxTitle.subtitle(subtitle);
    }
}
