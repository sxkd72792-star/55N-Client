package dev.n55.client.core;

import java.util.List;

public final class CategoryManager {
    private final ModuleManager modules;

    public CategoryManager(ModuleManager modules) { this.modules = modules; }

    public Category[] all() { return Category.values(); }

    public List<Module> modulesOf(Category category) { return modules.ofCategory(category); }
}
