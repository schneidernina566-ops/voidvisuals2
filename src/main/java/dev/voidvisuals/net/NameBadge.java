package dev.voidvisuals.net;

import dev.voidvisuals.theme.Theme;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FontDescription;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;

import java.util.UUID;

/** Das VoidVisuals-Logo (Stern) vor dem Nametag: Bitmap-Schrift mit eingefaerbtem Stern. */
public final class NameBadge {
    public static final Identifier FONT = Identifier.fromNamespaceAndPath("voidvisuals", "logo");
    /** Zeichen im Private-Use-Bereich, siehe assets/voidvisuals/font/logo.json. */
    public static final String GLYPH = "";

    private NameBadge() {
    }

    /** Reine Entscheidungslogik (ohne Minecraft-Klassen, damit testbar). */
    public static boolean shouldShow(UUID target, UUID self, boolean featureOn, boolean targetIsModUser) {
        if (!featureOn || target == null) {
            return false;
        }
        return target.equals(self) || targetIsModUser;
    }

    public static Component star(boolean rainbow) {
        int color = rainbow
                ? Theme.rainbow(System.currentTimeMillis() / 1000f * 0.4f * Theme.get().animationSpeed(), 0.7f) & 0xFFFFFF
                : Theme.get().primary() & 0xFFFFFF;
        Style style = Style.EMPTY.withFont(new FontDescription.Resource(FONT)).withColor(color);
        return Component.literal(GLYPH).withStyle(style);
    }

    /** Stern plus Leerzeichen vor dem urspruenglichen Namen. */
    public static Component decorate(Component original, boolean rainbow) {
        MutableComponent out = Component.empty();
        out.append(star(rainbow));
        out.append(Component.literal(" "));
        out.append(original);
        return out;
    }
}
