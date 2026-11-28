package dev.n55.client.setting;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.List;

public abstract class Setting<T> {
    public final String name;
    public final T defaultValue;
    protected T value;
    /** Hidden settings are saved to config but not shown in the ClickGUI. */
    public boolean hidden;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public T get() { return value; }
    public void set(T v) { this.value = v; }
    public void reset() { this.value = defaultValue; }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement element);

    public static final class Bool extends Setting<Boolean> {
        public Bool(String name, boolean def) { super(name, def); }
        @Override public JsonElement toJson() { return new JsonPrimitive(value); }
        @Override public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) value = e.getAsBoolean();
        }
    }

    public static final class Num extends Setting<Double> {
        public final double min, max, step;
        public Num(String name, double def, double min, double max, double step) {
            super(name, def);
            this.min = min; this.max = max; this.step = step;
            this.value = clamp(def);
        }
        public Num hidden() { this.hidden = true; return this; }
        private double clamp(double v) {
            if (step > 0) v = Math.round(v / step) * step;
            return Math.max(min, Math.min(max, v));
        }
        @Override public void set(Double v) { this.value = clamp(v); }
        @Override public JsonElement toJson() { return new JsonPrimitive(value); }
        @Override public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) value = clamp(e.getAsDouble());
        }
    }

    public static final class Mode extends Setting<String> {
        public final List<String> modes;
        public Mode(String name, String def, String... modes) {
            super(name, def);
            this.modes = List.of(modes);
            if (!this.modes.contains(def)) throw new IllegalArgumentException("Default mode not in list: " + def);
        }
        public void cycle() {
            int i = modes.indexOf(value);
            value = modes.get((i + 1) % modes.size());
        }
        @Override public JsonElement toJson() { return new JsonPrimitive(value); }
        @Override public void fromJson(JsonElement e) {
            if (e != null && e.isJsonPrimitive() && modes.contains(e.getAsString())) value = e.getAsString();
        }
    }
}
