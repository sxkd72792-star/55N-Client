package dev.n55.client.core;

public enum Category {
    RENDER("Render"),
    PLAYER("Player"),
    MOVEMENT("Movement"),
    WORLD("World"),
    CLIENT("Client");

    public final String displayName;

    Category(String displayName) { this.displayName = displayName; }
}
