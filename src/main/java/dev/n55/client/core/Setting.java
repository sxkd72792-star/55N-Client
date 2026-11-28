package dev.n55.client.core;

public abstract class Setting<T> {
    public final String name;
    protected T value;

    protected Setting(String name, T value) {
        this.name = name;
        this.value = value;
    }

    public T get() {
        return value;
    }

    public void set(T v) {
        this.value = v;
    }

    public abstract String save();

    public abstract void load(String s);

    public static final class Bool extends Setting<Boolean> {
        public Bool(String name, boolean v) {
            super(name, v);
        }

        public void toggle() {
            value = !value;
        }

        public String save() {
            return Boolean.toString(value);
        }

        public void load(String s) {
            value = Boolean.parseBoolean(s);
        }
    }

    public static final class Num extends Setting<Double> {
        public final double min, max, step;

        public Num(String name, double v, double min, double max, double step) {
            super(name, v);
            this.min = min;
            this.max = max;
            this.step = step;
        }

        @Override
        public void set(Double v) {
            double d = Math.max(min, Math.min(max, v));
            if (step > 0) d = Math.round(d / step) * step;
            value = d;
        }

        public int asInt() {
            return (int) Math.round(value);
        }

        public String display() {
            return step >= 1 ? Integer.toString(asInt()) : String.format("%.2f", value);
        }

        public String save() {
            return Double.toString(value);
        }

        public void load(String s) {
            try {
                set(Double.parseDouble(s));
            } catch (NumberFormatException ignored) {
            }
        }
    }

    public static final class Mode extends Setting<String> {
        public final String[] options;

        public Mode(String name, String... options) {
            super(name, options[0]);
            this.options = options;
        }

        public int index() {
            for (int i = 0; i < options.length; i++) if (options[i].equals(value)) return i;
            return 0;
        }

        public void cycle() {
            value = options[(index() + 1) % options.length];
        }

        public String save() {
            return value;
        }

        public void load(String s) {
            for (String o : options) if (o.equals(s)) value = s;
        }
    }
}
