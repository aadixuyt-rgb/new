package pl.kopia.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    private static final long KOPIA_FIRE_CHARGE_COOLDOWN_MS = 1500L;
    private static long kopia$nextFireChargeUseAt;

    // Blokujemy cale obsluzenie prawego przycisku, zanim klient wysle interakcje.
    // Dziala stale, bez ustawienia ON/OFF, takze przy przytrzymaniu przycisku.
    @Inject(method = "doItemUse()V", at = @At("HEAD"), cancellable = true)
    private void kopia$limitFireChargeUse(CallbackInfo ci) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player == null) return;

        boolean holdingFireCharge =
                client.player.getMainHandStack().isOf(Items.FIRE_CHARGE)
                        || client.player.getOffHandStack().isOf(Items.FIRE_CHARGE);
        if (!holdingFireCharge) return;

        long now = System.currentTimeMillis();
        if (now < kopia$nextFireChargeUseAt) {
            ci.cancel();
            return;
        }

        kopia$nextFireChargeUseAt = now + KOPIA_FIRE_CHARGE_COOLDOWN_MS;
    }
}
