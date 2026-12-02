//? if fabric {
package me.prum.no_liquid_nether.fabric;

import me.prum.no_liquid_nether.common.NoLiquidsNetherCommon;
import net.fabricmc.api.ModInitializer;

public class NoLiquidsNetherFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        // This code runs as soon as Minecraft is in a mod-load-ready state.
        // However, some things (like resources) may still be uninitialized.
        // Proceed with mild caution.
        NoLiquidsNetherCommon.init();
    }
}
//?}
