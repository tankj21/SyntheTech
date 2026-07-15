package com.synthetech.registry;

import com.synthetech.SyntheTech;
import com.synthetech.menu.OscillatorMenu;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.inventory.MenuType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.extensions.IMenuTypeExtension;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Supplier;

public final class ModMenus {
    private static final DeferredRegister<MenuType<?>> MENUS =
            DeferredRegister.create(Registries.MENU, SyntheTech.MOD_ID);

    public static final Supplier<MenuType<OscillatorMenu>> OSCILLATOR = MENUS.register(
            "oscillator",
            () -> IMenuTypeExtension.create(OscillatorMenu::new)
    );

    private ModMenus() {
    }

    public static void register(final IEventBus modBus) {
        MENUS.register(modBus);
    }
}
