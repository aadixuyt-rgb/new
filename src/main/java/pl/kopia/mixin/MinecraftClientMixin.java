package pl.kopia.mixin;

import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftClient.class)
public abstract class MinecraftClientMixin {
    private static final long KOPIA_ITEM_USE_COOLDOWN_NANOS = 1_500_000_000L;
    private static long kopia$nextLimitedItemUseNanos;

    // Ogranicza prawy przycisk, gdy Fire Charge albo barszcz jest w jednej z rak.
    // Przytrzymanie przycisku nie omija limitu: kolejna proba przejdzie po 1,5 s.
    @Inject(method = "doItemUse()V", at = @At("HEAD"), cancellable = true)
    private void kopia$limitSelectedItemUse(CallbackInfo ci) {
        MinecraftClient client = (MinecraftClient) (Object) this;
        if (client.player == null) return;

        boolean holdingLimitedItem = isLimitedItem(client.player.getMainHandStack().getItem())
                || isLimitedItem(client.player.getOffHandStack().getItem());
        if (!holdingLimitedItem) return;

        long now = System.nanoTime();
        if (now < kopia$nextLimitedItemUseNanos) {
            ci.cancel();
            return;
        }

        kopia$nextLimitedItemUseNanos = now + KOPIA_ITEM_USE_COOLDOWN_NANOS;
    }

    private static boolean isLimitedItem(net.minecraft.item.Item item) {
        return item == Items.FIRE_CHARGE || item == Items.BEETROOT_SOUP;
    }
}
