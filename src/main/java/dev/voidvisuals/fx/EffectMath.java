package dev.voidvisuals.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Geometrie der animierten Kill-Effekte. Reine Mathematik, ohne Minecraft-Klassen. */
public final class EffectMath {
    private EffectMath() {
    }

    /** Sanftes Auslaufen: schnell am Anfang, langsam am Ende (0..1 -> 0..1). */
    public static double easeOut(double t) {
        double c = clamp01(t);
        double u = 1.0 - c;
        return 1.0 - u * u * u;
    }

    public static double clamp01(double v) {
        return v < 0.0 ? 0.0 : Math.min(1.0, v);
    }

    /** Radius eines sich ausdehnenden Rings. */
    public static double ringRadius(int age, int duration, double max) {
        return max * easeOut(duration <= 0 ? 1.0 : (double) age / duration);
    }

    /** Punkt auf einer Spiralbahn: {x, y, z} relativ zum Zentrum. */
    public static double[] helixPoint(int strand, int age, int duration, double radius, double height) {
        double t = duration <= 0 ? 1.0 : clamp01((double) age / duration);
        double angle = age * 0.45 + strand * Math.PI;
        return new double[]{Math.cos(angle) * radius, height * t, Math.sin(angle) * radius};
    }

    /** Teilchen i von n, das nach innen gezogen wird (Schwarzes Loch). */
    public static double[] implodePoint(int index, int count, int age, int duration, double startRadius) {
        double t = duration <= 0 ? 1.0 : clamp01((double) age / duration);
        double r = startRadius * (1.0 - t) * (1.0 - t);
        double angle = index * 2.399963 + t * 7.0;
        double y = 0.9 + Math.sin(index * 1.7) * 0.6 * (1.0 - t);
        return new double[]{Math.cos(angle) * r, y, Math.sin(angle) * r};
    }

    /** Zickzack-Pfad von oben nach unten: {x, y, z}, y faellt von height bis 0. */
    public static List<double[]> lightningPath(Random rnd, double height, int segments, double jitter) {
        List<double[]> pts = new ArrayList<>();
        int n = Math.max(2, segments);
        double x = 0;
        double z = 0;
        for (int i = 0; i <= n; i++) {
            double y = height * (1.0 - (double) i / n);
            pts.add(new double[]{x, y, z});
            x += (rnd.nextDouble() - 0.5) * jitter;
            z += (rnd.nextDouble() - 0.5) * jitter;
            // Zum Boden hin wieder zur Mitte ziehen, damit der Einschlag genau am Ziel liegt.
            x *= 0.85;
            z *= 0.85;
        }
        double[] last = pts.get(pts.size() - 1);
        last[0] = 0;
        last[2] = 0;
        return pts;
    }

    /**
     * Umriss eines Grabsteins in einer senkrechten Ebene: {u, y}. u ist die Breite (-w/2..w/2),
     * y die Hoehe ab dem Boden. Unten gerade, oben ein Halbkreis.
     */
    public static List<double[]> gravestone(int pointsPerSide, double width, double height) {
        List<double[]> pts = new ArrayList<>();
        int n = Math.max(2, pointsPerSide);
        double half = width / 2.0;
        double shoulder = height - half;
        for (int i = 0; i <= n; i++) {
            double y = shoulder * i / n;
            pts.add(new double[]{-half, y});
            pts.add(new double[]{half, y});
        }
        for (int i = 0; i <= n; i++) {
            double a = Math.PI * i / n;
            pts.add(new double[]{Math.cos(a) * half, shoulder + Math.sin(a) * half});
        }
        for (int i = 0; i <= n; i++) {
            pts.add(new double[]{-half + width * i / n, 0.0});
        }
        return pts;
    }
}
