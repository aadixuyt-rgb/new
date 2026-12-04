package pl.kopia.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    private static final long KOPIA_FIRE_CHARGE_COOLDOWN_NANOS = 1_500_000_000L;
    private static long kopia$nextFireChargeUseNanos;

    // Ogranicza prawy przycisk tylko wtedy, gdy Fire Charge jest w jednej z rak.
    // Przytrzymanie przycisku nie omija limitu: kolejna proba przejdzie po 1,5 s.
    @Inject(method = "doItemUse()V", at = @At("HEAD"), cancellable = true)
    private void kopia$limitFireChargeUse(CallbackInfo ci) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player == null) return;

        boolean holdingFireCharge =
                client.player.getMainHandStack().isOf(Items.FIRE_CHARGE)
                        || client.player.getOffHandStack().isOf(Items.FIRE_CHARGE);
        if (!holdingFireCharge) return;

        long now = System.nanoTime();
        if (now < kopia$nextFireChargeUseNanos) {
            ci.cancel();
            return;
        }

        kopia$nextFireChargeUseNanos = now + KOPIA_FIRE_CHARGE_COOLDOWN_NANOS;
    }
}
