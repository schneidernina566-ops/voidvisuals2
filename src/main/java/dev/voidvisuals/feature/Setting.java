package dev.voidvisuals.feature;

import com.google.gson.JsonElement;

/**
 * Ein einstellbarer Wert eines Features. Wird als JSON gespeichert und in Profilen mitgefuehrt.
 */
public abstract class Setting<T> {
    private final String name;
    private final T defaultValue;
    private T value;

    protected Setting(String name, T defaultValue) {
        this.name = name;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getName() {
        return name;
    }

    public T get() {
        return value;
    }

    public void set(T newValue) {
        this.value = sanitize(newValue);
    }

    public void reset() {
        this.value = defaultValue;
    }

    /** Begrenzt den Wert auf einen gueltigen Bereich. Standard: unveraendert. */
    protected T sanitize(T candidate) {
        return candidate;
    }

    public abstract JsonElement toJson();

    /** Liest den Wert aus JSON. Ungueltige Daten werden ignoriert, der alte Wert bleibt. */
    public abstract void fromJson(JsonElement element);
}
