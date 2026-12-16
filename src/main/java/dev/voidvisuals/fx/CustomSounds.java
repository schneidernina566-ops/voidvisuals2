package dev.voidvisuals.fx;

import dev.voidvisuals.VoidVisualsClient;
import net.fabricmc.loader.api.FabricLoader;

import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;
import javax.sound.sampled.FloatControl;
import javax.sound.sampled.LineEvent;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Spielt eigene WAV-Dateien aus {@code config/voidvisuals/sounds/} ab, mit Lautstaerke und Tonhoehe.
 * OGG wird nicht unterstuetzt, weil Java dafuer keinen Decoder mitbringt.
 */
public final class CustomSounds {
    private CustomSounds() {
    }

    public static final Path DIR = FabricLoader.getInstance().getConfigDir().resolve("voidvisuals").resolve("sounds");
    private static final long MAX_BYTES = 5L * 1024 * 1024;
    private static final int MAX_PARALLEL = 4;
    private static final AtomicInteger RUNNING = new AtomicInteger();

    /** Macht aus einer Eingabe einen sicheren Dateinamen im Sounds-Ordner (kein Pfad, nur .wav). */
    public static String safeName(String input) {
        if (input == null) {
            return "";
        }
        String n = input.trim();
        int cut = Math.max(n.lastIndexOf('/'), n.lastIndexOf('\\'));
        if (cut >= 0) {
            n = n.substring(cut + 1);
        }
        if (n.isEmpty() || n.startsWith(".") || !n.toLowerCase(java.util.Locale.ROOT).endsWith(".wav")) {
            return "";
        }
        return n;
    }

    /** Tonhoehe mit zufaelliger Abweichung, begrenzt auf 0.5 bis 2.0. */
    public static float varied(float base, float variation, java.util.Random rnd) {
        float v = base + (rnd.nextFloat() * 2f - 1f) * Math.max(0f, variation);
        return Math.max(0.5f, Math.min(2.0f, v));
    }

    /** @return true, wenn die Datei gefunden wurde und die Wiedergabe gestartet wird */
    public static boolean play(String fileName, float volume, float pitch) {
        String safe = safeName(fileName);
        if (safe.isEmpty()) {
            return false;
        }
        Path file = DIR.resolve(safe).normalize();
        try {
            if (!file.startsWith(DIR.normalize()) || !Files.isRegularFile(file) || Files.size(file) > MAX_BYTES) {
                return false;
            }
        } catch (java.io.IOException e) {
            return false;
        }
        if (RUNNING.get() >= MAX_PARALLEL) {
            return true;
        }
        RUNNING.incrementAndGet();
        Thread t = new Thread(() -> {
            try (AudioInputStream in = AudioSystem.getAudioInputStream(file.toFile())) {
                AudioFormat f = in.getFormat();
                AudioFormat shifted = new AudioFormat(f.getEncoding(), f.getSampleRate() * pitch,
                        f.getSampleSizeInBits(), f.getChannels(), f.getFrameSize(), f.getFrameRate() * pitch, f.isBigEndian());
                try (AudioInputStream out = new AudioInputStream(in, shifted, in.getFrameLength())) {
                    Clip clip = AudioSystem.getClip();
                    clip.open(out);
                    if (clip.isControlSupported(FloatControl.Type.MASTER_GAIN)) {
                        FloatControl gain = (FloatControl) clip.getControl(FloatControl.Type.MASTER_GAIN);
                        float db = (float) (20.0 * Math.log10(Math.max(0.0001, volume)));
                        gain.setValue(Math.max(gain.getMinimum(), Math.min(gain.getMaximum(), db)));
                    }
                    clip.addLineListener(e -> {
                        if (e.getType() == LineEvent.Type.STOP) {
                            clip.close();
                        }
                    });
                    clip.start();
                }
            } catch (Exception e) {
                VoidVisualsClient.LOGGER.debug("Eigener Sound konnte nicht abgespielt werden: {}", e.toString());
            } finally {
                RUNNING.decrementAndGet();
            }
        }, "voidvisuals-sound");
        t.setDaemon(true);
        t.start();
        return true;
    }
}
