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

import java.util.Locale;

public class KopiaClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Regions.load();
        TextFilter.load();

        KeyBinding open = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.kopia.open", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_L, "category.kopia"));

        // L to domyslnie tez klawisz osiagniec, dlatego sprawdzamy klawisz sami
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

        // Zdjecie obrazu robimy we wczesnej fazie, zanim inne mody (np. tracery)
        // dorysuja cos na HUD-zie. Kopie rysujemy pozniej, w zwyklej fazie.
        Identifier early = Identifier.of("kopiaekranu", "early");
        HudRenderCallback.EVENT.addPhaseOrdering(early, Event.DEFAULT_PHASE);

        HudRenderCallback.EVENT.register(early, (context, tickCounter) -> {
            boolean editing = MinecraftClient.getInstance().currentScreen instanceof KopiaScreen;
            if (editing || !Regions.LIST.isEmpty()) {
                ScreenCopy.capture(context);
            }
        });

        // Pozna faza: po innych modach, wiec ich napisy tez sa juz zebrane
        Identifier late = Identifier.of("kopiaekranu", "late");
        HudRenderCallback.EVENT.addPhaseOrdering(Event.DEFAULT_PHASE, late);
        HudRenderCallback.EVENT.register(late, (context, tickCounter) -> {
            HudText.stop();
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.currentScreen instanceof KopiaScreen
                    || client.currentScreen instanceof TextListScreen) return;

            for (Region region : Regions.LIST) {
                ScreenCopy.draw(context, region);
            }
            if (TextFilter.settings.showHearts && client.player != null) {
                // Pod pierwszym okienkiem, a gdy go nie ma - w lewym gornym rogu
                int x = 5;
                int y = 5;
                if (!Regions.LIST.isEmpty()) {
                    Region first = Regions.LIST.get(0);
                    x = (int) (first.x * context.getScaledWindowWidth());
                    y = (int) ((first.y + first.srcH * first.scale) * context.getScaledWindowHeight()) + 3;
                }
                String hearts = String.format(Locale.ROOT, "Serca: %.1f / %.1f",
                        client.player.getHealth() / 2f, client.player.getMaxHealth() / 2f);
                context.drawText(client.textRenderer, hearts, x, y, 0xFFFF5555, true);
            }
        });
    }
}
