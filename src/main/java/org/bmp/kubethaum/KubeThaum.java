package org.bmp.kubethaum;

import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import org.bmp.kubethaum.event.ThaumaturgeEventBridge;
import org.bmp.kubethaum.event.spell.SpellEventBridge;

@Mod(KubeThaum.ID)
public final class KubeThaum {
    public static final String ID = "kubethaum";
    static boolean hasAddon() {
        return ModList.get().isLoaded("kubejs_thaumaturge");
    }

    public KubeThaum() {
        if (!hasAddon()) {
            ThaumaturgeEventBridge.register(NeoForge.EVENT_BUS);
            SpellEventBridge.register(NeoForge.EVENT_BUS);
        }
    }
}
