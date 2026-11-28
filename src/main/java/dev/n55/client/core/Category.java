package dev.n55.client.core;

public enum Category {
    CLIENT("Client"), COMBAT("Combat"), MOVEMENT("Movement"), PLAYER("Player"), RENDER("Render"), WORLD("World");

    public final String label;

    Category(String label) {
        this.label = label;
    }
}
