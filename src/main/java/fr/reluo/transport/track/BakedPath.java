package fr.reluo.transport.track;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Un chemin baké : une polyligne (suite de points) dont on connaît la longueur
 * d'arc cumulée. On peut l'échantillonner par "distance le long du chemin"
 * (railProgress) pour obtenir une position interpolée + une tangente (direction).
 *
 * <p>C'est la fondation géométrique du mouvement du métro. En V1, on construit
 * un chemin en dur (voie de démo). En V5, ce chemin sera généré depuis le réseau
 * de rails custom posé dans le monde (graphe + courbes de Bézier).
 *
 * <p>Le métro ne fait qu'avancer un scalaire {@code railProgress} (en blocs) et
 * demande ici la position correspondante : aucune physique vanilla impliquée.
 */
public final class BakedPath {

    private final List<Vec3> points;
    /** Longueur d'arc cumulée : cumulative[i] = distance du point 0 au point i. */
    private final double[] cumulative;
    private final double totalLength;
    private final boolean loop;

    private BakedPath(List<Vec3> points, boolean loop) {
        this.points = points;
        this.loop = loop;
        this.cumulative = new double[points.size()];
        double acc = 0;
        for (int i = 1; i < points.size(); i++) {
            acc += points.get(i).distanceTo(points.get(i - 1));
            cumulative[i] = acc;
        }
        this.totalLength = acc;
    }

    public double length() {
        return totalLength;
    }

    public boolean isLoop() {
        return loop;
    }

    /**
     * Échantillonne la position sur le chemin à la distance {@code dist} (en blocs)
     * depuis le début. Au-delà des extrémités : clampé (ou modulo si boucle).
     */
    public Vec3 positionAt(double dist) {
        if (points.size() == 1) {
            return points.get(0);
        }
        dist = normalize(dist);

        // Recherche du segment contenant 'dist'
        int seg = segmentIndexFor(dist);
        double segStart = cumulative[seg];
        double segLen = cumulative[seg + 1] - segStart;
        double t = segLen <= 1.0e-6 ? 0.0 : (dist - segStart) / segLen;

        Vec3 a = points.get(seg);
        Vec3 b = points.get(seg + 1);
        return a.add(b.subtract(a).scale(t));
    }

    /**
     * Direction (unitaire) du chemin à la distance {@code dist}. Calculée en
     * échantillonnant deux points proches (technique de tangente par différence
     * finie) pour rester stable même à l'arrêt.
     */
    public Vec3 tangentAt(double dist) {
        double delta = 0.1;
        Vec3 ahead = positionAt(dist + delta);
        Vec3 behind = positionAt(dist - delta);
        Vec3 dir = ahead.subtract(behind);
        if (dir.lengthSqr() < 1.0e-8) {
            // Dégénéré (chemin trop court) : direction par défaut +X
            return new Vec3(1, 0, 0);
        }
        return dir.normalize();
    }

    /** Ramène une distance dans [0, length] : clamp, ou modulo si le chemin boucle. */
    public double normalize(double dist) {
        if (totalLength <= 1.0e-6) {
            return 0;
        }
        if (loop) {
            double m = dist % totalLength;
            return m < 0 ? m + totalLength : m;
        }
        return Math.max(0, Math.min(totalLength, dist));
    }

    /** Indique si la distance a dépassé la fin (utile pour faire demi-tour en V1 non-bouclé). */
    public boolean isPastEnd(double dist) {
        return !loop && dist >= totalLength;
    }

    public boolean isBeforeStart(double dist) {
        return !loop && dist <= 0;
    }

    private int segmentIndexFor(double dist) {
        // cumulative est trié : recherche linéaire (chemins courts en V1 ; on
        // passera en binaire si besoin avec de longues voies).
        for (int i = 0; i < points.size() - 1; i++) {
            if (dist <= cumulative[i + 1]) {
                return i;
            }
        }
        return points.size() - 2;
    }

    // ---- Construction ----

    public static Builder builder() {
        return new Builder();
    }

    public static final class Builder {
        private final List<Vec3> pts = new ArrayList<>();
        private boolean loop = false;

        public Builder point(double x, double y, double z) {
            pts.add(new Vec3(x, y, z));
            return this;
        }

        public Builder point(Vec3 v) {
            pts.add(v);
            return this;
        }

        /**
         * Ajoute un virage en arc de cercle (grand rayon) entre la direction
         * courante et une nouvelle, échantillonné en {@code steps} points.
         * Centre = point de pivot ; on tourne autour de l'axe Y.
         */
        public Builder arc(Vec3 center, double radius, double startAngleDeg, double endAngleDeg, double y, int steps) {
            for (int i = 0; i <= steps; i++) {
                double t = (double) i / steps;
                double ang = Math.toRadians(startAngleDeg + (endAngleDeg - startAngleDeg) * t);
                double x = center.x + radius * Math.cos(ang);
                double z = center.z + radius * Math.sin(ang);
                pts.add(new Vec3(x, y, z));
            }
            return this;
        }

        public Builder looped(boolean v) {
            this.loop = v;
            return this;
        }

        public BakedPath build() {
            if (pts.isEmpty()) {
                throw new IllegalStateException("BakedPath needs at least one point");
            }
            return new BakedPath(new ArrayList<>(pts), loop);
        }
    }
}
