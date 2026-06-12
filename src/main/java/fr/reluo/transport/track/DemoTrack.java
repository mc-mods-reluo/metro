package fr.reluo.transport.track;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

/**
 * Voie de démonstration codée en dur (V1).
 *
 * <p>En attendant le réseau de rails posable dans le monde (étape 5), le métro
 * roule sur ce circuit fixe : deux longues lignes droites reliées par deux
 * virages à grand rayon, formant une boucle. Des "stations" sont définies à
 * certaines distances le long du chemin.
 *
 * <p>Le circuit est construit relativement à un point d'origine (là où le joueur
 * fait apparaître le métro), pour qu'on puisse le tester n'importe où.
 */
public final class DemoTrack {

    /** Demi-longueur des lignes droites (en blocs). */
    private static final double STRAIGHT = 40.0;
    /** Rayon des virages (grand rayon = courbe douce). */
    private static final double RADIUS = 12.0;
    private static final int ARC_STEPS = 16;

    private DemoTrack() {
    }

    /**
     * Construit la boucle de démo centrée sur {@code origin} (à hauteur origin.y).
     * Forme : un "stade" (deux droites + deux demi-cercles).
     */
    public static BakedPath build(Vec3 origin) {
        double y = origin.y;
        double cx = origin.x;
        double cz = origin.z;

        BakedPath.Builder b = BakedPath.builder();

        // Droite avant (de gauche à droite), à -RADIUS en Z
        b.point(cx - STRAIGHT, y, cz - RADIUS);
        b.point(cx + STRAIGHT, y, cz - RADIUS);
        // Virage droit (demi-cercle autour du centre droit)
        b.arc(new Vec3(cx + STRAIGHT, 0, cz), RADIUS, -90, 90, y, ARC_STEPS);
        // Droite arrière (de droite à gauche), à +RADIUS en Z
        b.point(cx + STRAIGHT, y, cz + RADIUS);
        b.point(cx - STRAIGHT, y, cz + RADIUS);
        // Virage gauche (demi-cercle autour du centre gauche) -> referme la boucle
        b.arc(new Vec3(cx - STRAIGHT, 0, cz), RADIUS, 90, 270, y, ARC_STEPS);

        return b.looped(true).build();
    }

    /**
     * Positions (en "distance le long du chemin", blocs) où se trouvent les stations.
     * Le métro s'y arrête. Calées au milieu de chaque ligne droite.
     */
    public static List<Double> stationDistances(BakedPath path) {
        List<Double> stations = new ArrayList<>();
        double len = path.length();
        // 2 stations opposées sur la boucle
        stations.add(len * 0.10);  // sur la droite avant
        stations.add(len * 0.60);  // sur la droite arrière
        return stations;
    }
}
