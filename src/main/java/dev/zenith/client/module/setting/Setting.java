package dev.zenith.client.module.setting;

import com.google.gson.JsonElement;

public abstract class Setting<T> {
    private final String name;
    private final String description;
    protected T value;
    protected final T defaultValue;
    private java.util.function.BooleanSupplier visibility = () -> true;

    protected Setting(String name, String description, T defaultValue) {
        this.name = name;
        this.description = description;
        this.defaultValue = defaultValue;
        this.value = defaultValue;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public T get() { return value; }
    public void set(T v) { this.value = v; }
    public T getDefault() { return defaultValue; }
    public void reset() { this.value = defaultValue; }

    public Setting<T> visibleWhen(java.util.function.BooleanSupplier s) { this.visibility = s; return this; }
    public boolean isVisible() { return visibility.getAsBoolean(); }

    public abstract JsonElement toJson();
    public abstract void fromJson(JsonElement element);
}
