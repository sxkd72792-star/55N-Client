package dev.n55.client.core;

public enum Category {
    RENDER("Render"),
    COMBAT("Combat"),
    PLAYER("Player"),
    MOVEMENT("Movement"),
    WORLD("World"),
    BASE("Base Finding"),
    CLIENT("Client");

    public final String displayName;

    Category(String displayName) { this.displayName = displayName; }
}
