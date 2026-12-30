package texmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TextureMenu implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("texturemenu", "main"));
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.texturemenu.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            WelcomeSession.observe(client.getConnection());
            while (key.consumeClick()) {
                if (client.screen == null) {
                    WelcomeSession.Greeting greeting = WelcomeSession.open(client.getConnection(), client.getUser().getName(), UiSettings.weatherCity);
                    client.setScreen(UiSettings.classic ? new LegacyMenuScreen(false, greeting) : new MenuScreen(false, greeting));
                }
            }
        });
    }
}
