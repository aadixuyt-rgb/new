package pl.kopia;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import org.lwjgl.glfw.GLFW;

public class KopiaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Regions.load();

        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.kopia.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.kopia"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.wasPressed()) {
                // L w grze domyslnie otwiera tez osiagniecia - nasze GUI ma pierwszenstwo
                if (client.player != null) {
                    client.setScreen(new KopiaScreen());
                }
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            boolean editing = MinecraftClient.getInstance().currentScreen instanceof KopiaScreen;
            if (!editing && Regions.LIST.isEmpty()) return;

            // Najpierw zapisujemy obraz gry, dopiero potem rysujemy kopie
            ScreenCopy.capture(context);
            if (!editing) {
                for (Region region : Regions.LIST) {
                    ScreenCopy.draw(context, region);
                }
            }
        });
    }
}
