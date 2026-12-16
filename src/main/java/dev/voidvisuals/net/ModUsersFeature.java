package dev.voidvisuals.net;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.voidvisuals.VoidVisualsClient;
import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.ColorSetting;
import dev.voidvisuals.feature.StringSetting;
import dev.voidvisuals.fx.Draw;
import dev.voidvisuals.hud.HudWidget;
import dev.voidvisuals.theme.Theme;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.player.LocalPlayer;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;

/**
 * Features 102-104: opt-in Mod-Erkennung. Wer das Feature einschaltet, stimmt zu: UUID, Name,
 * Mod-Version und Nametag-Stil gehen an das eingestellte Backend. Ausschalten loescht die Daten
 * dort (DELETE /v1/me). Ohne eingetragene Backend-URL passiert gar nichts.
 *
 * Anzeige: eine HUD-Liste mit Mod-Nutzern in der Naehe (Regenbogen-Nametag und Abzeichen).
 * Der Nametag ueber dem Kopf selbst braeuchte einen Mixin und ist hier nicht enthalten.
 */
public final class ModUsersFeature extends HudWidget {
    private record Remote(String uuid, String name, String nametag, String badge, int color,
                          Map<String, String> cosmetics) {
    }

    private final StringSetting backend = add(new StringSetting("Backend-URL", "", 200));
    private final ChoiceSetting nametag = add(new ChoiceSetting("Nametag", 0, "rainbow", "gradient", "solid", "glow"));
    private final ChoiceSetting badge = add(new ChoiceSetting("Abzeichen", 1, "none", "void", "star", "crown"));
    private final ColorSetting styleColor = add(new ColorSetting("Stilfarbe", 0xFFFFFFFF));
    private final BoolSetting invisible = add(new BoolSetting("Unsichtbar fuer andere", false));

    private final HttpClient http = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
    private final Map<String, Remote> nearby = new ConcurrentHashMap<>();
    private static volatile ModUsersFeature instance;
    private volatile String token;
    private volatile boolean connecting;
    private volatile String status = "";
    private long lastSync;

    public ModUsersFeature() {
        super("mod_users", "Mod-Nutzer & Nametag", "Regenbogen-Nametag und Anzeige anderer VoidVisuals-Nutzer (opt-in, Backend noetig)",
                Category.ITEMS, 0.8f, 0.3f);
        instance = this;
    }

    /** Cosmetics, die dieser Spieler laut Backend traegt (leer, wenn unbekannt). Werte werden vom Aufrufer geprueft. */
    public static Map<String, String> cosmeticsOf(UUID uuid) {
        ModUsersFeature f = instance;
        if (f == null || !f.isEnabled() || uuid == null) {
            return Map.of();
        }
        Remote r = f.nearby.get(backendUuid(uuid));
        return r == null ? Map.of() : r.cosmetics();
    }

    /** True, wenn das Backend diesen Spieler als VoidVisuals-Nutzer in der Naehe kennt. */
    public static boolean isModUser(UUID uuid) {
        ModUsersFeature f = instance;
        return f != null && f.isEnabled() && uuid != null && f.nearby.containsKey(backendUuid(uuid));
    }

    private String base() {
        String url = backend.get().trim();
        if (url.isEmpty() || !(url.startsWith("https://") || url.startsWith("http://localhost"))) {
            return null;
        }
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }

    private JsonObject styleJson() {
        JsonObject s = new JsonObject();
        s.addProperty("nametag", nametag.selected());
        s.addProperty("badge", badge.selected());
        s.addProperty("color", String.format("#%06X", styleColor.get() & 0xFFFFFF));
        dev.voidvisuals.cosmetics.CosmeticsFeature cos = dev.voidvisuals.cosmetics.CosmeticsFeature.instance;
        if (cos != null && cos.isEnabled()) {
            s.add("cosmetics", cos.selectionJson());
        }
        return s;
    }

    @Override
    protected void onEnable() {
        if (base() == null) {
            status = "Backend-URL fehlt (https://...)";
            return;
        }
        if (!invisible.get()) {
            connect();
        }
    }

    @Override
    protected void onDisable() {
        String b = base();
        String t = token;
        token = null;
        nearby.clear();
        if (b != null && t != null) {
            http.sendAsync(HttpRequest.newBuilder(URI.create(b + "/v1/me")).timeout(Duration.ofSeconds(5))
                    .header("Authorization", "Bearer " + t).DELETE().build(), HttpResponse.BodyHandlers.discarding());
        }
    }

    private void connect() {
        String b = base();
        if (b == null || connecting) {
            return;
        }
        connecting = true;
        status = "Verbinde...";
        post(b + "/v1/challenge", new JsonObject(), null).thenCompose(resp -> {
            String serverId = JsonParser.parseString(resp).getAsJsonObject().get("serverId").getAsString();
            Minecraft mc = Minecraft.getInstance();
            try {
                // Mojang-Beitritt: beweist dem Backend, dass wir diese UUID wirklich besitzen.
                mc.services().sessionService().joinServer(mc.getUser().getProfileId(), mc.getUser().getAccessToken(), serverId);
            } catch (Exception e) {
                throw new IllegalStateException("Mojang-Anmeldung fehlgeschlagen: " + e.getMessage(), e);
            }
            JsonObject body = new JsonObject();
            body.addProperty("uuid", mc.getUser().getProfileId().toString());
            body.addProperty("name", mc.getUser().getName());
            body.addProperty("serverId", serverId);
            body.addProperty("version", FabricLoader.getInstance().getModContainer(VoidVisualsClient.MOD_ID)
                    .map(c -> c.getMetadata().getVersion().getFriendlyString()).orElse("unknown"));
            body.add("style", styleJson());
            return post(b + "/v1/register", body, null);
        }).whenComplete((resp, err) -> {
            connecting = false;
            if (err != null) {
                status = "Fehler: " + rootMessage(err);
                return;
            }
            token = JsonParser.parseString(resp).getAsJsonObject().get("token").getAsString();
            status = "Verbunden";
        });
    }

    private static String rootMessage(Throwable t) {
        while (t.getCause() != null) {
            t = t.getCause();
        }
        return t.getMessage();
    }

    private java.util.concurrent.CompletableFuture<String> post(String url, JsonObject body, String bearer) {
        HttpRequest.Builder rb = HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofSeconds(6))
                .header("Content-Type", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(body.toString(), StandardCharsets.UTF_8));
        if (bearer != null) {
            rb.header("Authorization", "Bearer " + bearer);
        }
        return http.sendAsync(rb.build(), HttpResponse.BodyHandlers.ofString()).thenApply(r -> {
            if (r.statusCode() / 100 != 2) {
                throw new IllegalStateException("HTTP " + r.statusCode());
            }
            return r.body();
        });
    }

    @Override
    protected void onTick(Minecraft mc) {
        String b = base();
        LocalPlayer me = mc.player;
        if (b == null || me == null) {
            return;
        }
        long now = System.currentTimeMillis();
        if (now - lastSync < 30_000) {
            return;
        }
        lastSync = now;

        if (token == null && !invisible.get()) {
            connect();
        }
        String t = token;
        if (t != null) {
            post(b + "/v1/style", wrap(styleJson()), t).thenCompose(x -> post(b + "/v1/heartbeat", new JsonObject(), t));
        }

        List<String> ids = new ArrayList<>();
        for (AbstractClientPlayer p : mc.level.players()) {
            if (p != me && p.distanceTo(me) < 96f && ids.size() < 50) {
                ids.add(p.getUUID().toString().replace("-", ""));
            }
        }
        if (ids.isEmpty()) {
            nearby.clear();
            return;
        }
        String query = URLEncoder.encode(String.join(",", ids), StandardCharsets.UTF_8);
        http.sendAsync(HttpRequest.newBuilder(URI.create(b + "/v1/users?uuids=" + query)).timeout(Duration.ofSeconds(6)).GET().build(),
                HttpResponse.BodyHandlers.ofString()).thenAccept(r -> {
            if (r.statusCode() != 200) {
                return;
            }
            JsonArray arr = JsonParser.parseString(r.body()).getAsJsonObject().getAsJsonArray("users");
            nearby.clear();
            for (JsonElement e : arr) {
                JsonObject u = e.getAsJsonObject();
                JsonObject st = u.getAsJsonObject("style");
                Map<String, String> cos = new java.util.HashMap<>();
                if (st.has("cosmetics") && st.get("cosmetics").isJsonObject()) {
                    st.getAsJsonObject("cosmetics").entrySet().forEach(en -> {
                        if (en.getValue().isJsonPrimitive()) {
                            cos.put(en.getKey(), en.getValue().getAsString());
                        }
                    });
                }
                nearby.put(u.get("uuid").getAsString().replace("-", "").toLowerCase(java.util.Locale.ROOT), new Remote(u.get("uuid").getAsString(), u.get("name").getAsString(),
                        st.get("nametag").getAsString(), st.get("badge").getAsString(), parseColor(st.get("color").getAsString()), cos));
            }
        });
    }

    private static JsonObject wrap(JsonObject style) {
        JsonObject o = new JsonObject();
        o.add("style", style);
        return o;
    }

    private static int parseColor(String hex) {
        try {
            return 0xFF000000 | Integer.parseInt(hex.replace("#", ""), 16);
        } catch (NumberFormatException e) {
            return 0xFFFFFFFF;
        }
    }

    private static String badgeText(String badge) {
        return switch (badge) {
            case "void" -> "[V] ";
            case "star" -> "[*] ";
            case "crown" -> "[^] ";
            default -> "";
        };
    }

    private void drawName(GuiGraphics g, String style, String badgeKey, String name, int color, int x, int y) {
        float t = Draw.seconds() * Theme.get().animationSpeed();
        String prefix = badgeText(badgeKey);
        Draw.text(g, prefix, x, y, Theme.get().accent());
        int nx = x + Draw.width(prefix);
        switch (style) {
            case "rainbow" -> Draw.rainbowText(g, name, nx, y, t * 0.4f, 0.07f, 0.85f);
            case "gradient" -> {
                int cx = nx;
                for (int i = 0; i < name.length(); i++) {
                    float k = name.length() <= 1 ? 0f : i / (float) (name.length() - 1);
                    int c = lerp(color, Theme.get().accent(), (float) (0.5 + 0.5 * Math.sin(t + k * 3)));
                    String ch = String.valueOf(name.charAt(i));
                    Draw.text(g, ch, cx, y, c);
                    cx += Draw.width(ch);
                }
            }
            case "glow" -> {
                int glow = Draw.alpha(color, 0.35f + 0.25f * (float) Math.sin(t * 3));
                Draw.text(g, name, nx - 1, y, glow);
                Draw.text(g, name, nx + 1, y, glow);
                Draw.text(g, name, nx, y - 1, glow);
                Draw.text(g, name, nx, y + 1, glow);
                Draw.text(g, name, nx, y, color);
            }
            default -> Draw.text(g, name, nx, y, color);
        }
    }

    private static int lerp(int a, int b, float k) {
        int r = (int) (((a >> 16) & 0xFF) * (1 - k) + ((b >> 16) & 0xFF) * k);
        int gr = (int) (((a >> 8) & 0xFF) * (1 - k) + ((b >> 8) & 0xFF) * k);
        int bl = (int) ((a & 0xFF) * (1 - k) + (b & 0xFF) * k);
        return 0xFF000000 | (r << 16) | (gr << 8) | bl;
    }

    @Override
    protected void draw(GuiGraphics g, int x, int y, float td) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        List<Remote> list = new ArrayList<>(nearby.values());
        int rows = 2 + list.size();
        w = 140;
        h = rows * 11 + 6;
        Draw.panel(g, x, y, w, h);
        Draw.text(g, "VoidVisuals " + (token != null ? "online" : status), x + 4, y + 4, Theme.get().textMuted());
        drawName(g, nametag.selected(), badge.selected(), mc.player.getName().getString(), styleColor.get(), x + 4, y + 15);
        int row = 2;
        for (Remote r : list) {
            drawName(g, r.nametag(), r.badge(), r.name(), r.color(), x + 4, y + 4 + row * 11);
            row++;
        }
    }

    /** Nur fuer Tests und Diagnose: eigene UUID im Backend-Format. */
    public static String backendUuid(UUID uuid) {
        return uuid.toString().replace("-", "").toLowerCase(java.util.Locale.ROOT);
    }
}
