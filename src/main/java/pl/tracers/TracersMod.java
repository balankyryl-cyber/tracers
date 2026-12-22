package pl.tracers;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.util.Identifier;
import org.lwjgl.glfw.GLFW;

public class TracersMod implements ClientModInitializer {
    public static Config config;

    private static boolean openMenu = false;

    @Override
    public void onInitializeClient() {
        config = Config.load();

        KeyBinding.Category category = KeyBinding.Category.create(Identifier.of("tracers", "main"));

        KeyBinding menu = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tracers.menu", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        KeyBinding toggle = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.tracers.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_B, category));

        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registries) ->
                dispatcher.register(ClientCommandManager.literal("tracers").executes(ctx -> {
                    openMenu = true;
                    return 1;
                })));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (openMenu) {
                openMenu = false;
                client.setScreen(new ConfigScreen(null));
            }
            while (menu.wasPressed()) client.setScreen(new ConfigScreen(client.currentScreen));
            while (toggle.wasPressed()) {
                config.enabled = !config.enabled;
                config.save();
            }
        });

        HudElementRegistry.addLast(Identifier.of("tracers", "overlay"), Overlay::render);
    }
}
