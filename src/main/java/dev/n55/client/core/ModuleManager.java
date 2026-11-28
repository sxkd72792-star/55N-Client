package dev.n55.client.core;

import java.util.ArrayList;
import java.util.List;

public final class ModuleManager {
    private final List<Module> all = new ArrayList<>();

    public void register(Module m) {
        all.add(m);
    }

    public List<Module> all() {
        return all;
    }

    public List<Module> in(Category c) {
        List<Module> out = new ArrayList<>();
        for (Module m : all) if (m.category == c) out.add(m);
        return out;
    }

    public void tick() {
        for (Module m : all) if (m.toggleable() && m.isEnabled()) m.safeTick();
    }
}
