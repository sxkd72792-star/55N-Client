package dev.n55.client.core;

import dev.n55.client.N55Client;
import net.minecraft.client.MinecraftClient;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public final class ModuleManager {
    private final List<Module> modules = new ArrayList<>();

    public void register(Module module) {
        if (byName(module.getName()) != null) {
            throw new IllegalStateException("Duplicate module name: " + module.getName());
        }
        modules.add(module);
    }

    public List<Module> all() { return Collections.unmodifiableList(modules); }

    public Module byName(String name) {
        for (Module m : modules) if (m.getName().equalsIgnoreCase(name)) return m;
        return null;
    }

    public List<Module> ofCategory(Category category) {
        List<Module> out = new ArrayList<>();
        for (Module m : modules) if (m.getCategory() == category) out.add(m);
        return out;
    }

    public void tick(MinecraftClient client) {
        for (Module m : new ArrayList<>(modules)) {
            if (!m.isEnabled()) continue;
            try {
                m.onTick(client);
            } catch (Throwable t) {
                N55Client.LOGGER.error("Module '{}' crashed in tick; disabling it.", m.getName(), t);
                m.setEnabled(false);
            }
        }
    }
}
