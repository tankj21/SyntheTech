package com.synthetech.client.screen;

import com.synthetech.block.entity.OscillatorBlockEntity;
import com.synthetech.menu.OscillatorMenu;
import com.synthetech.network.SetOscillatorSettingsPayload;
import com.synthetech.signal.Waveform;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.Locale;
import java.util.function.Consumer;

public final class OscillatorScreen extends AbstractContainerScreen<OscillatorMenu> {
    private OscillatorMenu.UiState serverState;
    private Waveform draftWaveform;
    private double draftFrequencyHz;
    private boolean settingsDirty;
    private boolean awaitingAck;
    private int ticksSinceEdit;

    private Button waveformButton;
    private FrequencySlider frequencySlider;

    public OscillatorScreen(
            final OscillatorMenu menu,
            final Inventory inventory,
            final Component title
    ) {
        super(menu, inventory, title);
        imageWidth = 220;
        imageHeight = 142;
        serverState = menu.uiState();
        draftWaveform = serverState.waveform();
        draftFrequencyHz = serverState.frequencyHz();
    }

    @Override
    protected void init() {
        super.init();

        waveformButton = addRenderableWidget(Button.builder(
                waveformLabel(draftWaveform),
                ignored -> cycleWaveform()
        ).bounds(leftPos + 16, topPos + 48, 90, 20).build());

        frequencySlider = addRenderableWidget(new FrequencySlider(
                leftPos + 16,
                topPos + 78,
                188,
                20,
                draftFrequencyHz,
                this::editFrequency,
                this::submitSettings
        ));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        final var nextServerState = menu.uiState();

        if (!nextServerState.equals(serverState)) {
            serverState = nextServerState;
        }

        if (settingsDirty && settingsMatch(serverState)) {
            settingsDirty = false;
            awaitingAck = false;
        }

        if (!settingsDirty) {
            reconcileDraft(serverState);
        } else if (!awaitingAck && !frequencySlider.isDragging()) {
            if (++ticksSinceEdit >= 3) {
                submitSettings();
            }
        }
    }

    @Override
    protected void renderBg(
            final GuiGraphics graphics,
            final float partialTick,
            final int mouseX,
            final int mouseY
    ) {
        graphics.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xFF121820);
        graphics.fill(leftPos + 8, topPos + 28, leftPos + imageWidth - 8, topPos + 36, 0xFF253241);

        final var energyWidth = (int) Math.round(
                204.0 * serverState.energy() / OscillatorBlockEntity.ENERGY_CAPACITY
        );
        graphics.fill(leftPos + 8, topPos + 28, leftPos + 8 + energyWidth, topPos + 36, 0xFF39C5BB);
    }

    @Override
    protected void renderLabels(final GuiGraphics graphics, final int mouseX, final int mouseY) {
        graphics.drawString(font, title, 8, 8, 0xFFE8F1F8, false);
        graphics.drawString(
                font,
                Component.literal("FE: %,d / %,d".formatted(
                        serverState.energy(),
                        OscillatorBlockEntity.ENERGY_CAPACITY
                )),
                8,
                18,
                0xFFB8C7D1,
                false
        );
        graphics.drawString(
                font,
                Component.literal(serverState.active() ? "OUTPUT ACTIVE" : "OUTPUT MUTED"),
                16,
                112,
                serverState.active() ? 0xFF62E6A7 : 0xFFE66B6B,
                false
        );
    }

    private void cycleWaveform() {
        final var waveforms = Waveform.values();
        draftWaveform = waveforms[(draftWaveform.ordinal() + 1) % waveforms.length];
        waveformButton.setMessage(waveformLabel(draftWaveform));
        markEdited();
        submitSettings();
    }

    private void editFrequency(final double frequencyHz) {
        draftFrequencyHz = frequencyHz;
        markEdited();
    }

    private void markEdited() {
        settingsDirty = true;
        awaitingAck = false;
        ticksSinceEdit = 0;
    }

    private void submitSettings() {
        if (!settingsDirty) {
            return;
        }
        PacketDistributor.sendToServer(new SetOscillatorSettingsPayload(
                menu.blockPos(),
                draftWaveform,
                draftFrequencyHz
        ));
        awaitingAck = true;
    }

    private boolean settingsMatch(final OscillatorMenu.UiState state) {
        return state.waveform() == draftWaveform
                && Math.abs(state.frequencyHz() - draftFrequencyHz) < 0.001;
    }

    private void reconcileDraft(final OscillatorMenu.UiState state) {
        if (draftWaveform != state.waveform()) {
            draftWaveform = state.waveform();
            waveformButton.setMessage(waveformLabel(draftWaveform));
        }
        if (Math.abs(draftFrequencyHz - state.frequencyHz()) >= 0.001) {
            draftFrequencyHz = state.frequencyHz();
            frequencySlider.setFrequency(draftFrequencyHz);
        }
    }

    private static Component waveformLabel(final Waveform waveform) {
        return Component.literal("Wave: " + waveform.serializedName().toUpperCase(Locale.ROOT));
    }

    private static final class FrequencySlider extends AbstractSliderButton {
        private static final double MIN_HZ = 1.0;
        private static final double MAX_HZ = 20_000.0;

        private final Consumer<Double> onChanged;
        private final Runnable onCommitted;
        private boolean dragging;

        private FrequencySlider(
                final int x,
                final int y,
                final int width,
                final int height,
                final double frequencyHz,
                final Consumer<Double> onChanged,
                final Runnable onCommitted
        ) {
            super(x, y, width, height, Component.empty(), normalize(frequencyHz));
            this.onChanged = onChanged;
            this.onCommitted = onCommitted;
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Frequency: %.1f Hz".formatted(frequency())));
        }

        @Override
        protected void applyValue() {
            final var frequency = frequency();
            onChanged.accept(frequency);
            updateMessage();
        }

        @Override
        public void onClick(final double mouseX, final double mouseY) {
            dragging = true;
            super.onClick(mouseX, mouseY);
        }

        @Override
        public void onRelease(final double mouseX, final double mouseY) {
            super.onRelease(mouseX, mouseY);
            dragging = false;
            onCommitted.run();
        }

        private boolean isDragging() {
            return dragging;
        }

        private void setFrequency(final double frequencyHz) {
            value = normalize(frequencyHz);
            updateMessage();
        }

        private double frequency() {
            final var raw = MIN_HZ * Math.pow(MAX_HZ / MIN_HZ, value);
            return Math.round(raw * 10.0) / 10.0;
        }

        private static double normalize(final double frequencyHz) {
            final var clamped = Math.clamp(frequencyHz, MIN_HZ, MAX_HZ);
            return Math.log(clamped / MIN_HZ) / Math.log(MAX_HZ / MIN_HZ);
        }
    }
}
