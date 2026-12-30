package texmenu;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TextureMenu implements ClientModInitializer {
    private static final SoundEvent OPEN = SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("texturemenu","ui.open"));
    @Override
    public void onInitializeClient() {
        KeyMapping.Category category = KeyMapping.Category.register(
                Identifier.fromNamespaceAndPath("texturemenu", "main"));
        KeyMapping key = KeyBindingHelper.registerKeyBinding(new KeyMapping(
                "key.texturemenu.open", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (key.consumeClick()) {
                if (client.screen == null) {
                    client.setScreen(UiSettings.classic ? new LegacyMenuScreen(false) : new MenuScreen(false));
                    client.getSoundManager().play(SimpleSoundInstance.forUI(OPEN,1f,0.9f));
                }
            }
        });
    }
}
