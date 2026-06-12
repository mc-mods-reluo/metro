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
     * Construit une boucle de démo qui DÉMARRE au point {@code origin}
     * (railProgress 0 = origine), pour que le métro apparaisse exactement là où
     * le joueur a cliqué. Forme : un "stade" (deux droites + deux demi-cercles).
     */
    public static BakedPath build(Vec3 origin) {
        double y = origin.y;
        double ox = origin.x;
        double oz = origin.z;

        BakedPath.Builder b = BakedPath.builder();

        // Droite "aller" : de l'origine vers +X
        b.point(ox, y, oz);
        b.point(ox + 2 * STRAIGHT, y, oz);
        // Virage à droite (demi-cercle), centre décalé de +RADIUS en Z
        b.arc(new Vec3(ox + 2 * STRAIGHT, 0, oz + RADIUS), RADIUS, -90, 90, y, ARC_STEPS);
        // Droite "retour" : à +2*RADIUS en Z, de +X vers l'origine
        b.point(ox + 2 * STRAIGHT, y, oz + 2 * RADIUS);
        b.point(ox, y, oz + 2 * RADIUS);
        // Virage à droite -> referme la boucle vers l'origine
        b.arc(new Vec3(ox, 0, oz + RADIUS), RADIUS, 90, 270, y, ARC_STEPS);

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
