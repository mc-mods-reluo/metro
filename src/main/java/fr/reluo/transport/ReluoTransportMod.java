package fr.reluo.transport;

import com.mojang.logging.LogUtils;
import fr.reluo.transport.client.MetroClient;
import fr.reluo.transport.registry.ModEntities;
import fr.reluo.transport.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Reluo Transport — un mod de véhicules pour Minecraft.
 *
 * Premier véhicule : un métro automatique à deux voitures qui roule sur une voie
 * de démo (boucle avec virages larges), s'arrête en station, ouvre/ferme ses
 * portes animées et transporte des passagers assis.
 *
 * D'autres véhicules viendront (avion biplace, etc.). Voir OBJECTIFS.md et
 * ARCHITECTURE.md pour la vision complète (V2/V3).
 */
@Mod(ReluoTransportMod.MOD_ID)
public class ReluoTransportMod {

    public static final String MOD_ID = "reluo_transport";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ReluoTransportMod(IEventBus modEventBus) {
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);

        modEventBus.addListener(ModItems::onBuildCreativeTabs);

        // Enregistrement du rendu uniquement côté client (serveur dédié = pas de rendu).
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            MetroClient.init(modEventBus);
        }

        LOGGER.info("Reluo Transport chargé — en voiture !");
    }
}
