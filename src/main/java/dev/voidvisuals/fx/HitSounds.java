package dev.voidvisuals.fx;

import dev.voidvisuals.feature.BoolSetting;
import dev.voidvisuals.feature.Category;
import dev.voidvisuals.feature.ChoiceSetting;
import dev.voidvisuals.feature.Feature;
import dev.voidvisuals.feature.FloatSetting;
import dev.voidvisuals.feature.StringSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;

import java.util.Random;

/** Eigene Toene bei Treffer und Kill: eingebaute Sounds oder deine WAV-Datei, mit zufaelliger Tonhoehe. */
public final class HitSounds extends Feature {
    private static final String[] OPTIONS = {"Aus", "Ping", "Glocke", "Kristall", "Crit", "Level-Up", "Totem", "Eigene WAV-Datei"};
    private static final Random RND = new Random();

    private final ChoiceSetting hit = add(new ChoiceSetting("Ton bei Treffer", 1, OPTIONS));
    private final ChoiceSetting kill = add(new ChoiceSetting("Ton bei Kill", 5, OPTIONS));
    private final StringSetting file = add(new StringSetting("WAV-Datei", "hit.wav", 64));
    private final FloatSetting volume = add(new FloatSetting("Lautstärke", 0.6f, 0.05f, 1f));
    private final FloatSetting pitch = add(new FloatSetting("Tonhöhe", 1f, 0.5f, 2f));
    private final FloatSetting variation = add(new FloatSetting("Variation", 0.08f, 0f, 0.5f));
    private final BoolSetting preview = add(new BoolSetting("Treffer-Ton testen", false));

    public HitSounds() {
        super("hit_sounds", "Hit-Sounds", "Eigener Ton bei Treffer und Kill. Eigene WAV-Dateien liegen in config/voidvisuals/sounds",
                Category.COMBAT);
    }

    private static SoundEvent builtIn(int index) {
        return switch (index) {
            case 1 -> SoundEvents.NOTE_BLOCK_PLING.value();
            case 2 -> SoundEvents.NOTE_BLOCK_BELL.value();
            case 3 -> SoundEvents.AMETHYST_BLOCK_CHIME;
            case 4 -> SoundEvents.PLAYER_ATTACK_CRIT;
            case 5 -> SoundEvents.PLAYER_LEVELUP;
            case 6 -> SoundEvents.TOTEM_USE;
            default -> null;
        };
    }

    private void play(Minecraft mc, int choice) {
        if (choice == 0) {
            return;
        }
        float p = CustomSounds.varied(pitch.get(), variation.get(), RND);
        if (choice == OPTIONS.length - 1) {
            if (!CustomSounds.play(file.get(), volume.get(), p)) {
                // Datei fehlt: lieber ein hoerbarer Ersatz als Stille.
                mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), p, volume.get()));
            }
            return;
        }
        SoundEvent ev = builtIn(choice);
        if (ev != null) {
            mc.getSoundManager().play(SimpleSoundInstance.forUI(ev, p, volume.get()));
        }
    }

    @Override
    protected void onTick(Minecraft mc) {
        if (preview.get()) {
            preview.set(false);
            play(mc, hit.get());
        }
        PlayerState s = PlayerState.I;
        if (!s.hitThisTick) {
            return;
        }
        play(mc, s.killThisTick ? kill.get() : hit.get());
    }
}
