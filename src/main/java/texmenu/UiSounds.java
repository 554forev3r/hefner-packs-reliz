package texmenu;

import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvent;

/** Short, local interface sounds. No sound is played for a no-op navigation. */
final class UiSounds {
    private static final SoundEvent CLOSE = event("ui.close");
    private static final SoundEvent SETTINGS_OPEN = event("ui.settings_open");
    private static final SoundEvent SETTINGS_CLOSE = event("ui.settings_close");

    private static SoundEvent event(String path) {
        return SoundEvent.createVariableRangeEvent(Identifier.fromNamespaceAndPath("texturemenu",path));
    }
    private static void play(Minecraft client, SoundEvent event) {
        if (client != null) client.getSoundManager().play(SimpleSoundInstance.forUI(event,1f,0.9f));
    }
    static void closeMenu(Minecraft client) {
        play(client,CLOSE);
    }
    static void settingsChanged(Minecraft client,boolean open) {
        play(client,open?SETTINGS_OPEN:SETTINGS_CLOSE);
    }
    private UiSounds() {}
}
