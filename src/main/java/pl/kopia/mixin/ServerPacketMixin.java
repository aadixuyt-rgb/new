package pl.kopia.mixin;

import net.minecraft.client.network.ClientPlayNetworkHandler;
import net.minecraft.network.packet.s2c.play.SubtitleS2CPacket;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import pl.kopia.ServerMessages;

/** Rejestruje wylacznie podtytuly dostarczone klientowi w pakietach serwera. */
@Mixin(ClientPlayNetworkHandler.class)
public abstract class ServerPacketMixin {
    @Inject(method = "onSubtitle", at = @At("HEAD"))
    private void kopia$subtitle(SubtitleS2CPacket packet, CallbackInfo ci) {
        ServerMessages.receive("Podtytuł", packet.text());
    }
}
