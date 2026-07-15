package com.synthetech.registry;

import com.synthetech.SyntheTech;
import com.synthetech.block.OscillatorBlock;
import com.synthetech.block.SeparatorBlock;
import com.synthetech.block.CableBlock;
import com.synthetech.block.MixerBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(SyntheTech.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(SyntheTech.MOD_ID);

    public static final DeferredBlock<OscillatorBlock> OSCILLATOR = BLOCKS.registerBlock(
            "oscillator",
            OscillatorBlock::new,
            BlockBehaviour.Properties.of()
                    .strength(3.5f)
                    .sound(SoundType.METAL)
    );

    public static final DeferredItem<BlockItem> OSCILLATOR_ITEM = ITEMS.registerSimpleBlockItem(
            OSCILLATOR,
            new Item.Properties()
    );

    public static final DeferredBlock<SeparatorBlock> SEPARATOR = BLOCKS.registerBlock(
            "separator",
            SeparatorBlock::new,
            BlockBehaviour.Properties.of()
                    .strength(4.0f)
                    .sound(SoundType.METAL)
    );

    public static final DeferredItem<BlockItem> SEPARATOR_ITEM = ITEMS.registerSimpleBlockItem(
            SEPARATOR,
            new Item.Properties()
    );

    public static final DeferredBlock<CableBlock> WAVE_CABLE = BLOCKS.registerBlock(
            "wave_cable",
            CableBlock::new,
            BlockBehaviour.Properties.of()
                    .strength(0.8f)
                    .sound(SoundType.METAL)
                    .noOcclusion()
    );

    public static final DeferredItem<BlockItem> WAVE_CABLE_ITEM = ITEMS.registerSimpleBlockItem(
            WAVE_CABLE,
            new Item.Properties()
    );

    public static final DeferredBlock<MixerBlock> MIXER = BLOCKS.registerBlock(
            "mixer",
            MixerBlock::new,
            BlockBehaviour.Properties.of()
                    .strength(3.5f)
                    .sound(SoundType.METAL)
    );

    public static final DeferredItem<BlockItem> MIXER_ITEM = ITEMS.registerSimpleBlockItem(
            MIXER,
            new Item.Properties()
    );

    private ModBlocks() {
    }

    public static void register(final IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
    }
}
