package pl.kopia.mixin;

import net.minecraft.client.gui.hud.InGameHud;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kopia.ServerMessages;

/** Napisy nad paskiem przedmiotow, tytuly i podtytuly. */
@Mixin(InGameHud.class)
public abstract class ServerTextMixin {
    @Inject(method = "setOverlayMessage", at = @At("HEAD"))
    private void kopia$overlay(Text message, boolean tinted, CallbackInfo ci) {
        ServerMessages.receive("Nad paskiem", message);
    }

    @Inject(method = "setTitle", at = @At("HEAD"))
    private void kopia$title(Text title, CallbackInfo ci) {
        ServerMessages.receive("Tytuł", title);
    }

    @Inject(method = "setSubtitle", at = @At("HEAD"))
    private void kopia$subtitle(Text subtitle, CallbackInfo ci) {
        ServerMessages.receive("Podtytuł", subtitle);
    }
}
