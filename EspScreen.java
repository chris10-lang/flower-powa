package com.example.xrayhub.gui;

import com.example.xrayhub.Esp;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public class EspScreen extends Screen {
    private final Screen parent;

    public EspScreen(Screen parent) {
        super(Component.literal("Block ESP"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int x = width / 2 - 75, y = height / 2 - 40;
        addRenderableWidget(Button.builder(label("ESP", Esp.enabled), b -> {
            Esp.enabled = !Esp.enabled;
            b.setMessage(label("ESP", Esp.enabled));
        }).bounds(x, y, 150, 20).build());
        addRenderableWidget(Button.builder(label("Tracers", Esp.tracers), b -> {
            Esp.tracers = !Esp.tracers;
            b.setMessage(label("Tracers", Esp.tracers));
        }).bounds(x, y + 24, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Choose blocks"),
                b -> minecraft.setScreen(new BlockSelectScreen(this))).bounds(x, y + 48, 150, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Done"), b -> onClose())
                .bounds(x, y + 72, 150, 20).build());
    }

    private static Component label(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "ON" : "OFF"));
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
