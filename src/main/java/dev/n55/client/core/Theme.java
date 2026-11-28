package dev.n55.client.core;

public record Theme(String name, int accent, int accent2, int bg, int panel, int text) {
    public static final Theme[] ALL = {
            new Theme("Neon", 0xFF00F0FF, 0xFFB400FF, 0xFF0A0A14, 0xE6141428, 0xFFEAEAFF),
            new Theme("Sand", 0xFFE3B341, 0xFFB5651D, 0xFF1A140C, 0xE62A2114, 0xFFF5E6C8),
            new Theme("Ocean", 0xFF2DA8FF, 0xFF00D1B2, 0xFF06121F, 0xE60E2236, 0xFFE3F2FF),
            new Theme("Anubis", 0xFFFFC857, 0xFFC9A227, 0xFF0B0B0B, 0xE6161616, 0xFFF2E8CF),
            new Theme("Blood", 0xFFFF3B3B, 0xFFB00020, 0xFF0F0709, 0xE61D0E11, 0xFFFFE5E5)
    };
    public static Theme current = ALL[0];

    public static void select(String name) {
        for (Theme t : ALL) if (t.name.equals(name)) current = t;
    }
}
