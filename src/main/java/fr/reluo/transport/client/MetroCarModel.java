package fr.reluo.transport.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Modèle d'UNE voiture de métro : une caisse allongée avec un toit et deux portes
 * coulissantes (gauche/droite) qui s'écartent quand les portes s'ouvrent.
 *
 * <p>Convention de modèle d'entité Minecraft : on construit avec Y croissant VERS
 * LE BAS (le renderer applique un flip {@code scale(-1,-1,1)} qui remet à l'endroit).
 * Donc ici : le sol de la caisse est à y=0, et le toit à y NÉGATIF (vers le haut
 * après flip). L'axe X est la longueur de la rame, Z la largeur.
 *
 * <p>Le renderer dessine ce modèle deux fois (voiture de tête + voiture arrière).
 */
public class MetroCarModel extends EntityModel<MetroTrainRenderState> {

    private final ModelPart leftDoor;
    private final ModelPart rightDoor;
    /** Course max d'une porte (en unités de modèle = 1/16 bloc) quand ouverte. */
    private static final float DOOR_TRAVEL = 8.0f;

    public MetroCarModel(ModelPart root) {
        super(root);
        ModelPart body = root.getChild("body");
        this.leftDoor = body.getChild("left_door");
        this.rightDoor = body.getChild("right_door");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        // Dimensions en unités 1/16 bloc : longueur 40 (X), hauteur 30 (Y), largeur 28 (Z)
        // Y va vers le bas : toit à y=-30, sol à y=0.
        int len = 40, hgt = 30, wid = 28;
        float hx = len / 2f;   // demi-longueur
        float hz = wid / 2f;   // demi-largeur

        // Plancher (fine dalle juste sous y=0)
        body.addOrReplaceChild("floor",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-hx, -2, -hz, len, 2, wid),
                PartPose.ZERO);

        // Toit (en haut = y négatif)
        body.addOrReplaceChild("roof",
                CubeListBuilder.create().texOffs(0, 40)
                        .addBox(-hx, -hgt, -hz, len, 3, wid),
                PartPose.ZERO);

        // Bouts avant/arrière (parois pleines aux extrémités en X)
        body.addOrReplaceChild("front_wall",
                CubeListBuilder.create().texOffs(0, 80)
                        .addBox(hx - 2, -hgt, -hz, 2, hgt, wid),
                PartPose.ZERO);
        body.addOrReplaceChild("back_wall",
                CubeListBuilder.create().texOffs(0, 80)
                        .addBox(-hx, -hgt, -hz, 2, hgt, wid),
                PartPose.ZERO);

        // Parois latérales : un panneau plein de chaque côté, avec une ouverture
        // centrale (largeur ~16) pour les portes. 2 segments par côté.
        int hole = 16;
        int seg = (len - hole) / 2;
        for (int s = 0; s < 2; s++) {
            float zSide = (s == 0) ? (hz - 2) : (-hz);  // côté +Z / côté -Z
            body.addOrReplaceChild("side" + s + "_front",
                    CubeListBuilder.create().texOffs(0, 120)
                            .addBox(hole / 2f, -hgt + 2, zSide, seg, hgt - 4, 2),
                    PartPose.ZERO);
            body.addOrReplaceChild("side" + s + "_back",
                    CubeListBuilder.create().texOffs(0, 120)
                            .addBox(-hole / 2f - seg, -hgt + 2, zSide, seg, hgt - 4, 2),
                    PartPose.ZERO);
        }

        // Portes coulissantes au centre (côté +Z). Une gauche, une droite, qui
        // glissent en sens opposés à l'ouverture.
        body.addOrReplaceChild("left_door",
                CubeListBuilder.create().texOffs(120, 0)
                        .addBox(-hole / 2f, -hgt + 3, hz - 2, hole / 2f, hgt - 6, 2),
                PartPose.ZERO);
        body.addOrReplaceChild("right_door",
                CubeListBuilder.create().texOffs(120, 0)
                        .addBox(0, -hgt + 3, hz - 2, hole / 2f, hgt - 6, 2),
                PartPose.ZERO);

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(MetroTrainRenderState state) {
        super.setupAnim(state);
        // Easing cosinus : ouverture/fermeture douces (courbe en S).
        float eased = (float) ((1.0 - Math.cos(Math.PI * state.doorProgress)) / 2.0);
        float travel = eased * DOOR_TRAVEL;
        leftDoor.x = -travel;
        rightDoor.x = travel;
    }
}
