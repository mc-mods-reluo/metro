package fr.reluo.metro;

import com.mojang.logging.LogUtils;
import fr.reluo.metro.client.MetroClient;
import fr.reluo.metro.registry.ModEntities;
import fr.reluo.metro.registry.ModItems;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLEnvironment;
import org.slf4j.Logger;

/**
 * Mod Metro — un système de métro automatique à deux voitures.
 *
 * V1 : rame qui roule sur une voie de démo (boucle avec virages larges),
 * s'arrête en station, ouvre/ferme ses portes animées, transporte des passagers
 * assis. Voir OBJECTIFS.md et ARCHITECTURE.md pour la vision complète (V2/V3).
 */
@Mod(MetroMod.MOD_ID)
public class MetroMod {

    public static final String MOD_ID = "metro";
    public static final Logger LOGGER = LogUtils.getLogger();

    public MetroMod(IEventBus modEventBus) {
        ModEntities.ENTITIES.register(modEventBus);
        ModItems.ITEMS.register(modEventBus);

        modEventBus.addListener(ModItems::onBuildCreativeTabs);

        // Enregistrement du rendu uniquement côté client (serveur dédié = pas de rendu).
        if (FMLEnvironment.getDist() == Dist.CLIENT) {
            MetroClient.init(modEventBus);
        }

        LOGGER.info("Metro mod chargé — en voiture !");
    }
}
