package com.synthetech;

import com.synthetech.capability.ModCapabilities;
import com.synthetech.network.ModNetworking;
import com.synthetech.registry.ModBlockEntities;
import com.synthetech.registry.ModBlocks;
import com.synthetech.registry.ModDataComponents;
import com.synthetech.registry.ModMenus;
import com.synthetech.registry.ModRecipes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;

@Mod(SyntheTech.MOD_ID)
public final class SyntheTech {
    public static final String MOD_ID = "synthetech";

    public SyntheTech(final IEventBus modBus) {
        ModBlocks.register(modBus);
        ModBlockEntities.register(modBus);
        ModDataComponents.register(modBus);
        ModMenus.register(modBus);
        ModRecipes.register(modBus);
        modBus.addListener(ModCapabilities::register);
        modBus.addListener(ModNetworking::register);
    }
}
