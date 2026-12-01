package pl.kopia;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.event.Event;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.advancement.AdvancementsScreen;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class KopiaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Regions.load();
        ServerMessages.load();

        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.kopia.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.kopia"));

        // L to domyslnie tez klawisz osiagniec, dlatego sprawdzamy klawisz sami.
        boolean[] wasDown = {false};
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            InputUtil.Key key = KeyBindingHelper.getBoundKeyOf(open);
            boolean down = key.getCategory() == InputUtil.Type.KEYSYM
                    && key.getCode() != GLFW.GLFW_KEY_UNKNOWN
                    && InputUtil.isKeyPressed(client.getWindow().getHandle(), key.getCode());

            if (down && !wasDown[0] && client.player != null
                    && (client.currentScreen == null || client.currentScreen instanceof AdvancementsScreen)) {
                client.setScreen(new KopiaScreen());
            }
            wasDown[0] = down;
        });

        // Zapis obrazu wczesniej niz callbacki dodatkow, ktore dorysowuja np. tracery.
        Identifier early = Identifier.of("kopiaekranu", "early");
        HudRenderCallback.EVENT.addPhaseOrdering(early, Event.DEFAULT_PHASE);

        HudRenderCallback.EVENT.register(early, (context, tickCounter) -> {
            HudText.stop();
            boolean editing = MinecraftClient.getInstance().currentScreen instanceof KopiaScreen;
            if (editing || !Regions.LIST.isEmpty()) {
                ScreenCopy.capture(context);
            }
        });

        HudRenderCallback.EVENT.register((context, tickCounter) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.currentScreen instanceof KopiaScreen
                    || client.currentScreen instanceof MessageListScreen
                    || client.currentScreen instanceof MessageEditorScreen) return;

            for (Region region : Regions.LIST) {
                ScreenCopy.draw(context, region);
            }
        });
    }
}
