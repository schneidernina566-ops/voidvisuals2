package dev.voidvisuals.feature;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Auswahl aus einer festen Liste von Namen. Im JSON als Name gespeichert. */
public final class ChoiceSetting extends Setting<Integer> {
    private final String[] options;

    public ChoiceSetting(String name, int defaultIndex, String... options) {
        super(name, Math.max(0, Math.min(options.length - 1, defaultIndex)));
        this.options = options;
    }

    public String[] getOptions() {
        return options;
    }

    public String selected() {
        return options[get()];
    }

    public void cycle() {
        set((get() + 1) % options.length);
    }

    @Override
    protected Integer sanitize(Integer candidate) {
        if (candidate == null) {
            return get();
        }
        return Math.max(0, Math.min(options.length - 1, candidate));
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(selected());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element == null || !element.isJsonPrimitive() || !element.getAsJsonPrimitive().isString()) {
            return;
        }
        String wanted = element.getAsString();
        for (int i = 0; i < options.length; i++) {
            if (options[i].equalsIgnoreCase(wanted)) {
                set(i);
                return;
            }
        }
    }
}
