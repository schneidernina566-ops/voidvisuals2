package dev.voidvisuals.feature;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class FloatSetting extends Setting<Float> {
    private final float min;
    private final float max;

    public FloatSetting(String name, float defaultValue, float min, float max) {
        super(name, Math.max(min, Math.min(max, defaultValue)));
        this.min = min;
        this.max = max;
    }

    public float getMin() {
        return min;
    }

    public float getMax() {
        return max;
    }

    @Override
    protected Float sanitize(Float candidate) {
        if (candidate == null || candidate.isNaN() || candidate.isInfinite()) {
            return get();
        }
        return Math.max(min, Math.min(max, candidate));
    }

    @Override
    public JsonElement toJson() {
        return new JsonPrimitive(get());
    }

    @Override
    public void fromJson(JsonElement element) {
        if (element != null && element.isJsonPrimitive() && element.getAsJsonPrimitive().isNumber()) {
            set(element.getAsFloat());
        }
    }
}
