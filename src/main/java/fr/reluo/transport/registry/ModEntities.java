package fr.reluo.transport.registry;

import fr.reluo.transport.ReluoTransportMod;
import fr.reluo.transport.entity.MetroTrainEntity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Enregistrement des entités du mod. */
public final class ModEntities {

    public static final DeferredRegister.Entities ENTITIES =
            DeferredRegister.createEntities(ReluoTransportMod.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<MetroTrainEntity>> METRO_TRAIN =
            ENTITIES.registerEntityType(
                    "metro_train",
                    MetroTrainEntity::new,
                    MobCategory.MISC,
                    builder -> builder
                            .sized(2.6f, 2.6f)           // hitbox large (métro à cheval sur le rail)
                            .clientTrackingRange(12)      // assez loin pour voir la rame approcher d'un quai
                            .updateInterval(2)            // sync fréquente : mouvement fluide
            );

    private ModEntities() {
    }
}
