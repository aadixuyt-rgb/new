package pl.kopia.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.OverlayMessageS2CPacket;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import net.minecraft.network.packet.s2c.play.TitleS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kopia.ServerMessages;

/** Rejestruje jedynie teksty dostarczone klientowi w pakietach serwera. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ServerPacketMixin {
    @Inject(method = "onOverlayMessage", at = @At("HEAD"))
    private void kopia$overlay(OverlayMessageS2CPacket packet, CallbackInfo ci) {
        ServerMessages.receive("Komunikat HUD", packet.text());
    }

    @Inject(method = "onTitle", at = @At("HEAD"))
    private void kopia$title(TitleS2CPacket packet, CallbackInfo ci) {
        ServerMessages.receive("Tytuł", packet.text());
    }

    @Inject(method = "onSubtitle", at = @At("HEAD"))
    private void kopia$subtitle(SubtitleS2CPacket packet, CallbackInfo ci) {
        ServerMessages.receive("Podtytuł", packet.text());
    }
}
