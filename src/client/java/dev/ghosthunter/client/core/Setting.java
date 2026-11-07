package dev.ghosthunter.client.core;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/** A typed, resettable value whose decoder shares the same bounds as its editor. */
public abstract sealed class Setting<T> {
    private final String name;
    private final T initial;
    private T value;

    private Setting(String name, T initial) {
        this.name = name;
        this.initial = Objects.requireNonNull(initial);
        value = initial;
    }

    public final String name() { return name; }
    public final T get() { return value; }
    public final void reset() { value = initial; }
    public final void set(T proposed) {
        value = proposed == null ? initial : normalize(proposed);
    }

    T normalize(T proposed) { return proposed; }
    abstract T decode(JsonPrimitive value);
    public abstract JsonPrimitive encode();
    public String label() { return get().toString(); }

    public final void read(JsonElement json) {
        reset();
        if (json != null && json.isJsonPrimitive()) {
            try {
                set(decode(json.getAsJsonPrimitive()));
            } catch (IllegalArgumentException | UnsupportedOperationException ignored) {
                // Invalid individual settings retain their defaults.
            }
        }
    }

    public static final class BooleanSetting extends Setting<Boolean> {
        public BooleanSetting(String name, boolean initial) { super(name, initial); }
        @Override Boolean decode(JsonPrimitive value) { return value.isBoolean() ? value.getAsBoolean() : null; }
        @Override public JsonPrimitive encode() { return new JsonPrimitive(get()); }
        @Override public String label() { return get() ? "On" : "Off"; }
    }

    public static final class NumberSetting extends Setting<Double> {
        public final double min;
        public final double max;
        private final double step;

        public NumberSetting(String name, double initial, double min, double max, double step) {
            super(name, initial);
            if (!Double.isFinite(initial) || !Double.isFinite(min) || !Double.isFinite(max)
                    || !Double.isFinite(step) || min >= max || step <= 0 || initial < min || initial > max) {
                throw new IllegalArgumentException(name);
            }
            this.min = min;
            this.max = max;
            this.step = step;
        }

        @Override Double normalize(Double proposed) {
            if (!Double.isFinite(proposed)) {
                reset();
                return get();
            }
            double bounded = Math.clamp(proposed, min, max);
            return Math.clamp(min + Math.round((bounded - min) / step) * step, min, max);
        }

        @Override Double decode(JsonPrimitive value) { return value.isNumber() ? value.getAsDouble() : null; }
        @Override public JsonPrimitive encode() { return new JsonPrimitive(get()); }
        @Override public String label() { return String.format(Locale.ROOT, "%.2f", get()); }
        public double fraction() { return (get() - min) / (max - min); }
        public void setFraction(double fraction) { set(min + (max - min) * fraction); }
    }

    public static final class EnumSetting extends Setting<String> {
        private final List<String> choices;

        public EnumSetting(String name, String initial, String... choices) {
            super(name, initial);
            this.choices = List.of(choices);
            if (!this.choices.contains(initial)) throw new IllegalArgumentException(name);
        }

        @Override String normalize(String proposed) {
            if (choices.contains(proposed)) return proposed;
            reset();
            return get();
        }

        @Override String decode(JsonPrimitive value) { return value.isString() ? value.getAsString() : null; }
        @Override public JsonPrimitive encode() { return new JsonPrimitive(get()); }
        public void cycle(int direction) {
            set(choices.get(Math.floorMod(choices.indexOf(get()) + direction, choices.size())));
        }
    }

    public static final class ColorSetting extends Setting<Integer> {
        public ColorSetting(String name, int initial) { super(name, initial | 0xff000000); }
        @Override Integer normalize(Integer proposed) { return proposed | 0xff000000; }
        @Override Integer decode(JsonPrimitive value) {
            return value.isString() && value.getAsString().matches("#[0-9a-fA-F]{6}")
                    ? Integer.parseInt(value.getAsString().substring(1), 16) : null;
        }
        @Override public JsonPrimitive encode() { return new JsonPrimitive(label()); }
        @Override public String label() { return String.format(Locale.ROOT, "#%06X", get() & 0xffffff); }
    }

    /** Stores vanilla key translation tokens, which are independent of keyboard layouts. */
    public static final class KeybindSetting extends Setting<String> {
        public static final String UNBOUND = "key.keyboard.unknown";

        public KeybindSetting(String name) { super(name, UNBOUND); }
        @Override String normalize(String proposed) {
            return proposed.length() <= 80 && proposed.matches("key\\.(keyboard|scancode|mouse)\\.[a-z0-9_.-]+")
                    ? proposed : UNBOUND;
        }
        @Override String decode(JsonPrimitive value) { return value.isString() ? value.getAsString() : null; }
        @Override public JsonPrimitive encode() { return new JsonPrimitive(get()); }
        @Override public String label() { return get().substring(get().lastIndexOf('.') + 1); }
    }
}
