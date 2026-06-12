package fr.reluo.transport.client;

import com.mojang.blaze3d.vertex.PoseStack;
import fr.reluo.transport.ReluoTransportMod;
import fr.reluo.transport.entity.MetroTrainEntity;
import com.mojang.math.Axis;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.Vec3;

/**
 * Rendu du métro : dessine le modèle d'une voiture DEUX fois (tête + queue),
 * chaque voiture placée et orientée le long du chemin via les offsets calculés
 * dans le render-state.
 *
 * <p>Le PoseStack arrive déjà translaté à la position (interpolée) de l'entité.
 * On applique donc des offsets RELATIFS pour chaque voiture.
 */
public class MetroTrainRenderer extends EntityRenderer<MetroTrainEntity, MetroTrainRenderState> {

    public static final ModelLayerLocation CAR_LAYER =
            new ModelLayerLocation(Identifier.fromNamespaceAndPath(ReluoTransportMod.MOD_ID, "metro_car"), "main");

    private static final Identifier TEXTURE =
            Identifier.fromNamespaceAndPath(ReluoTransportMod.MOD_ID, "textures/entity/metro_car.png");

    private final MetroCarModel model;

    public MetroTrainRenderer(EntityRendererProvider.Context context) {
        super(context);
        this.model = new MetroCarModel(context.bakeLayer(CAR_LAYER));
    }

    @Override
    public MetroTrainRenderState createRenderState() {
        return new MetroTrainRenderState();
    }

    @Override
    public void extractRenderState(MetroTrainEntity entity, MetroTrainRenderState state, float partialTicks) {
        super.extractRenderState(entity, state, partialTicks);
        double progress = entity.getRailProgress();
        state.railProgress = progress;
        state.doorProgress = entity.getDoorProgress();

        // Position monde de l'origine de l'entité (le PoseStack y sera centré)
        Vec3 origin = entity.position();

        Vec3 head = entity.carPosition(progress, 0);
        Vec3 tail = entity.carPosition(progress, 1);
        state.headOffsetX = head.x - origin.x;
        state.headOffsetY = head.y - origin.y;
        state.headOffsetZ = head.z - origin.z;
        state.tailOffsetX = tail.x - origin.x;
        state.tailOffsetY = tail.y - origin.y;
        state.tailOffsetZ = tail.z - origin.z;
        state.carYawHead = entity.carYaw(progress, 0);
        state.carYawTail = entity.carYaw(progress, 1);
    }

    @Override
    public void submit(MetroTrainRenderState state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        super.submit(state, poseStack, collector, camera);

        model.setupAnim(state);

        int light = state.lightCoords; // éclairage réel de l'entité (plus naturel)
        int overlay = OverlayTexture.NO_OVERLAY;

        // Voiture de tête
        renderCar(state, poseStack, collector,
                state.headOffsetX, state.headOffsetY, state.headOffsetZ, state.carYawHead, light, overlay);
        // Voiture arrière
        renderCar(state, poseStack, collector,
                state.tailOffsetX, state.tailOffsetY, state.tailOffsetZ, state.carYawTail, light, overlay);
    }

    private void renderCar(MetroTrainRenderState state, PoseStack poseStack, SubmitNodeCollector collector,
                           double ox, double oy, double oz, float yaw, int light, int overlay) {
        poseStack.pushPose();
        // 1. Se placer à la position monde de cette voiture (relatif à l'origine entité).
        poseStack.translate(ox, oy, oz);
        // 2. Orienter selon la direction de la voie.
        poseStack.mulPose(Axis.YP.rotationDegrees(180.0f - yaw));
        // 3. Convention modèle d'entité Minecraft : flip X/Y (le pipeline gère déjà
        //    l'échelle 1/16, donc PAS de division ici). Le modèle est construit
        //    avec son origine au sol (y va vers le bas dans le repère modèle).
        poseStack.scale(-1.0f, -1.0f, 1.0f);

        collector.submitModel(model, state, poseStack, TEXTURE, light, overlay, -1, null);

        poseStack.popPose();
    }
}
