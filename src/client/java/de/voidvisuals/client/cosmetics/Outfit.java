package de.voidvisuals.client.cosmetics;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import java.util.EnumMap;
import java.util.Map;

/** What somebody wears: one cosmetic per place with its options. */
public final class Outfit {
	public record Item(Cosmetic c, Options o) {
	}

	public String name;
	public final Map<Slot, Item> items = new EnumMap<>(Slot.class);
	/** Entries that could not be found, for example deleted own cosmetics. */
	public int missing;

	public Outfit(String name) {
		this.name = name;
	}

	public Item get(Slot s) {
		return items.get(s);
	}

	public boolean empty() {
		return items.isEmpty();
	}

	public Outfit copy(String newName) {
		Outfit o = new Outfit(newName);
		items.forEach((s, i) -> o.items.put(s, new Item(i.c, i.o.copy())));
		return o;
	}

	public JsonObject save() {
		JsonObject json = new JsonObject();
		json.addProperty("name", name);
		JsonObject list = new JsonObject();
		items.forEach((s, i) -> {
			JsonObject e = new JsonObject();
			e.addProperty("id", i.c.id);
			JsonObject o = i.o.save();
			if (!o.isEmpty()) {
				e.add("options", o);
			}
			list.add(s.id, e);
		});
		json.add("items", list);
		return json;
	}

	/** Reads an outfit. Broken entries are skipped, the result is never null. */
	public static Outfit load(JsonObject json, String fallback) {
		String name = json.has("name") && json.get("name").isJsonPrimitive() ? json.get("name").getAsString().strip() : fallback;
		Outfit out = new Outfit(name.isEmpty() ? fallback : name.substring(0, Math.min(24, name.length())));
		if (json.has("items") && json.get("items").isJsonObject()) {
			for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("items").entrySet()) {
				Slot slot = Slot.byId(e.getKey());
				if (slot == null || !e.getValue().isJsonObject()) {
					continue;
				}
				JsonObject o = e.getValue().getAsJsonObject();
				Cosmetic c = o.has("id") && o.get("id").isJsonPrimitive() ? Catalog.get(o.get("id").getAsString()) : null;
				if (c == null || c.slot != slot) {
					out.missing++;
					continue;
				}
				Options options = new Options(c);
				if (o.has("options") && o.get("options").isJsonObject()) {
					options.load(o.getAsJsonObject("options"));
				}
				out.items.put(slot, new Item(c, options));
			}
		}
		return out;
	}
}
