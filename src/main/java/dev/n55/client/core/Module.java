package dev.n55.client.core;

import dev.n55.client.N55Client;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public abstract class Module {
    public final String name;
    public final String description;
    public final Category category;
    public boolean expanded;
    public int key = -1;
    public boolean keyDown;
    public float anim;
    protected final MinecraftClient mc = MinecraftClient.getInstance();
    private final List<Setting<?>> settings = new ArrayList<>();
    private boolean enabled;

    protected Module(String name, String description, Category category) {
        this.name = name;
        this.description = description;
        this.category = category;
    }

    protected <S extends Setting<?>> S add(S s) {
        settings.add(s);
        return s;
    }

    public List<Setting<?>> getSettings() {
        return Collections.unmodifiableList(settings);
    }

    public boolean toggleable() {
        return true;
    }

    public boolean isEnabled() {
        return !toggleable() || enabled;
    }

    public void toggle() {
        setEnabled(!enabled);
    }

    public void setEnabled(boolean v) {
        if (!toggleable() || v == enabled) return;
        enabled = v;
        try {
            if (v) onEnable();
            else onDisable();
        } catch (Throwable t) {
            N55Client.LOGGER.error("Module '{}' failed; disabling it.", name, t);
            enabled = false;
        }
        Config.save();
    }

    /** True when this module must stay off because we're on a server and "Allow on servers" is off. */
    public boolean blocked(Setting.Bool allowServers) {
        return !mc.isInSingleplayer() && !allowServers.get();
    }

    public void safeTick() {
        try {
            onTick();
        } catch (Throwable t) {
            N55Client.LOGGER.error("Module '{}' crashed in tick; disabling it.", name, t);
            enabled = false;
        }
    }

    public void onEnable() {
    }

    public void onDisable() {
    }

    public void onTick() {
    }
}
