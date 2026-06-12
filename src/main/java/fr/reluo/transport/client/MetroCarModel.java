package fr.reluo.transport.client;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;

/**
 * Modèle d'UNE voiture de métro : une caisse allongée, un toit, et deux portes
 * coulissantes (gauche/droite) qui s'écartent quand les portes s'ouvrent.
 *
 * <p>Le renderer dessine ce modèle deux fois (voiture de tête + voiture arrière).
 * L'animation des portes lit {@code doorProgress} depuis le render-state via
 * {@link #setupAnim} avec un easing cosinus (départ/arrivée doux).
 *
 * <p>Échelle : 1 unité de modèle = 1/16 de bloc (convention Minecraft). La caisse
 * fait ~3 blocs de long, 2 de large, 2 de haut.
 */
public class MetroCarModel extends EntityModel<MetroTrainRenderState> {

    private final ModelPart leftDoor;
    private final ModelPart rightDoor;
    /** Course max d'une porte (en unités de modèle) quand totalement ouverte. */
    private static final float DOOR_TRAVEL = 7.0f;

    public MetroCarModel(ModelPart root) {
        super(root);
        ModelPart body = root.getChild("body");
        this.leftDoor = body.getChild("left_door");
        this.rightDoor = body.getChild("right_door");
    }

    public static LayerDefinition createBodyLayer() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();

        // "body" : conteneur centré ; on construit la caisse dedans.
        PartDefinition body = root.addOrReplaceChild("body", CubeListBuilder.create(), PartPose.ZERO);

        // Dimensions (en unités 1/16 bloc) : 48 long (x), 30 haut (y), 28 large (z)
        int len = 48, hgt = 28, wid = 28;
        float hx = len / 2f, hz = wid / 2f;

        // Plancher
        body.addOrReplaceChild("floor",
                CubeListBuilder.create().texOffs(0, 0)
                        .addBox(-hx, 0, -hz, len, 2, wid),
                PartPose.offset(0, -2, 0));

        // Toit
        body.addOrReplaceChild("roof",
                CubeListBuilder.create().texOffs(0, 40)
                        .addBox(-hx, -hgt, -hz, len, 3, wid),
                PartPose.offset(0, -2, 0));

        // Parois avant/arrière (bouts)
        body.addOrReplaceChild("front_wall",
                CubeListBuilder.create().texOffs(0, 80)
                        .addBox(hx - 2, -hgt, -hz, 2, hgt, wid),
                PartPose.offset(0, -2, 0));
        body.addOrReplaceChild("back_wall",
                CubeListBuilder.create().texOffs(0, 80)
                        .addBox(-hx, -hgt, -hz, 2, hgt, wid),
                PartPose.offset(0, -2, 0));

        // Parois latérales avec une ouverture centrale (pour les portes) :
        // on fait 2 segments de paroi de chaque côté, laissant un trou au milieu.
        int sideSeg = (len - 20) / 2; // longueur d'un segment de paroi (trou de 20 au centre)
        for (int sign = -1; sign <= 1; sign += 2) {
            float zSide = sign * (hz - 1);
            // segment avant
            body.addOrReplaceChild("side_" + sign + "_front",
                    CubeListBuilder.create().texOffs(0, 120)
                            .addBox(10, -hgt, zSide - 1, sideSeg, hgt - 6, 2),
                    PartPose.offset(0, -2, 0));
            // segment arrière
            body.addOrReplaceChild("side_" + sign + "_back",
                    CubeListBuilder.create().texOffs(0, 120)
                            .addBox(-10 - sideSeg, -hgt, zSide - 1, sideSeg, hgt - 6, 2),
                    PartPose.offset(0, -2, 0));
        }

        // Portes coulissantes : une à gauche, une à droite, au centre de la caisse.
        // Pivot placé au centre pour pouvoir les translater à l'ouverture.
        body.addOrReplaceChild("left_door",
                CubeListBuilder.create().texOffs(120, 0)
                        .addBox(-10, -hgt + 2, hz - 1, 10, hgt - 6, 1),
                PartPose.offset(0, -2, 0));
        body.addOrReplaceChild("right_door",
                CubeListBuilder.create().texOffs(120, 0)
                        .addBox(0, -hgt + 2, hz - 1, 10, hgt - 6, 1),
                PartPose.offset(0, -2, 0));

        return LayerDefinition.create(mesh, 256, 256);
    }

    @Override
    public void setupAnim(MetroTrainRenderState state) {
        super.setupAnim(state);
        // Easing cosinus : départ et fin d'ouverture doux (courbe en S).
        float eased = (float) ((1.0 - Math.cos(Math.PI * state.doorProgress)) / 2.0);
        float travel = eased * DOOR_TRAVEL;
        // Les deux portes glissent en sens opposés le long de X (la caisse).
        leftDoor.x = -travel;
        rightDoor.x = travel;
    }
}
