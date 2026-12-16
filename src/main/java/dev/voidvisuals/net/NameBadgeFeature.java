package dev.voidvisuals.net;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;

/**
 * Zeigt das VoidVisuals-Stern-Logo vor dem Nametag: immer bei dir selbst, bei anderen nur, wenn die
 * Mod-Erkennung (Mod-Nutzer & Nametag, Backend noetig) sie als VoidVisuals-Nutzer kennt.
 * Das Zeichnen selbst passiert im Mixin {@code AvatarRendererMixin}.
 */
public final class NameBadgeFeature extends Feature {
    public static NameBadgeFeature instance;

    private final BoolSetting showOwn = add(new BoolSetting("Eigenen Namen in 3. Person zeigen", true));
    private final ChoiceSetting style = add(new ChoiceSetting("Stern-Farbe", 0, "Lila (Theme)", "Regenbogen"));

    public NameBadgeFeature() {
        super("name_badge", "Stern am Nametag", "VoidVisuals-Logo (Stern) vor dem Namen: bei dir und bei anderen Mod-Nutzern",
                Category.WORLD);
        instance = this;
    }

    public boolean showOwnName() {
        return showOwn.get();
    }

    public boolean rainbow() {
        return style.get() == 1;
    }
}
