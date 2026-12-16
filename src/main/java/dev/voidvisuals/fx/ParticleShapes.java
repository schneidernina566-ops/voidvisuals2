package dev.voidvisuals.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Erzeugt Positionen und Geschwindigkeiten fuer Partikel-Muster relativ zu den Fuessen
 * eines Ziels. Reine Mathematik ohne Minecraft-Klassen.
 */
public final class ParticleShapes {
    private ParticleShapes() {
    }

    public enum Shape {
        COLUMN("Säule"), RING("Ring"), SPIRAL("Spirale"), BURST("Burst"), FOUNTAIN("Fontäne");

        private final String label;

        Shape(String label) {
            this.label = label;
        }

        public String label() {
            return label;
        }

        public static String[] labels() {
            Shape[] all = values();
            String[] out = new String[all.length];
            for (int i = 0; i < all.length; i++) {
                out[i] = all[i].label;
            }
            return out;
        }
    }

    public record P(double x, double y, double z, double vx, double vy, double vz) {
    }

    public static List<P> generate(Shape shape, int count, Random rnd) {
        int n = Math.max(0, Math.min(count, 200));
        List<P> out = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            double f = n <= 1 ? 0.0 : (double) i / (n - 1);
            switch (shape) {
                case COLUMN -> {
                    double a = rnd.nextDouble() * Math.PI * 2;
                    double r = 0.25 * rnd.nextDouble();
                    out.add(new P(Math.cos(a) * r, 2.4 * f, Math.sin(a) * r, 0, 0.04, 0));
                }
                case RING -> {
                    double a = Math.PI * 2 * i / Math.max(1, n);
                    out.add(new P(Math.cos(a) * 0.9, 0.15, Math.sin(a) * 0.9,
                            Math.cos(a) * 0.07, 0.02, Math.sin(a) * 0.07));
                }
                case SPIRAL -> {
                    double a = i * 0.55;
                    out.add(new P(Math.cos(a) * 0.8, 2.2 * f, Math.sin(a) * 0.8,
                            -Math.sin(a) * 0.05, 0.03, Math.cos(a) * 0.05));
                }
                case BURST -> {
                    double x = rnd.nextGaussian();
                    double y = rnd.nextGaussian();
                    double z = rnd.nextGaussian();
                    double len = Math.sqrt(x * x + y * y + z * z);
                    if (len < 1e-6) {
                        x = 0;
                        y = 1;
                        z = 0;
                        len = 1;
                    }
                    out.add(new P(0, 0.9, 0, x / len * 0.22, y / len * 0.22, z / len * 0.22));
                }
                case FOUNTAIN -> out.add(new P((rnd.nextDouble() - 0.5) * 0.2, 0.1, (rnd.nextDouble() - 0.5) * 0.2,
                        (rnd.nextDouble() - 0.5) * 0.12, 0.35 + rnd.nextDouble() * 0.2, (rnd.nextDouble() - 0.5) * 0.12));
            }
        }
        return out;
    }
}
