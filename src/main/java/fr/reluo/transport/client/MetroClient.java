package fr.reluo.transport.client;

import fr.reluo.transport.registry.ModEntities;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * Enregistrement côté client : le renderer du métro et la définition de modèle
 * (layer) de sa caisse. Appelé depuis le constructeur du mod uniquement côté
 * client (via Dist check), pour ne pas charger ces classes sur un serveur dédié.
 */
public final class MetroClient {

    /** Branche les listeners de rendu sur le bus du mod. */
    public static void init(IEventBus modEventBus) {
        modEventBus.addListener(MetroClient::onRegisterRenderers);
        modEventBus.addListener(MetroClient::onRegisterLayers);
    }

    private static void onRegisterRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerEntityRenderer(ModEntities.METRO_TRAIN.get(), MetroTrainRenderer::new);
    }

    private static void onRegisterLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(MetroTrainRenderer.CAR_LAYER, MetroCarModel::createBodyLayer);
    }

    private MetroClient() {
    }
}
