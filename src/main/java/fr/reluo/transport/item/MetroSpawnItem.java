package fr.reluo.transport.item;

import fr.reluo.transport.ReluoTransportMod;
import fr.reluo.transport.entity.MetroTrainEntity;
import fr.reluo.transport.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;

/**
 * Item qui fait apparaître un métro au-dessus du bloc visé.
 *
 * En V1, le métro spawné construit sa propre voie de démo (boucle) centrée sur
 * le point d'apparition, puis roule automatiquement. On utilise un spawn FORCÉ
 * (create + addFreshEntity) pour ne pas être refusé par les vérifications de
 * placement de EntityType.spawn() (la hitbox du métro est large).
 */
public class MetroSpawnItem extends Item {

    public MetroSpawnItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel serverLevel)) {
            // Côté client : on signale juste un succès, le serveur fait le vrai travail.
            return InteractionResult.SUCCESS;
        }

        // Position d'apparition : juste au-dessus de la face cliquée.
        BlockPos clicked = context.getClickedPos();
        Direction face = context.getClickedFace();
        BlockPos spawnPos = clicked.relative(face);
        Vec3 center = new Vec3(spawnPos.getX() + 0.5, spawnPos.getY(), spawnPos.getZ() + 0.5);

        MetroTrainEntity metro = ModEntities.METRO_TRAIN.get()
                .create(serverLevel, EntitySpawnReason.SPAWN_ITEM_USE);

        if (metro == null) {
            ReluoTransportMod.LOGGER.warn("Metro: create() a renvoyé null, spawn impossible");
            return InteractionResult.FAIL;
        }

        metro.snapTo(center.x, center.y, center.z, metro.getYRot(), metro.getXRot());
        boolean added = serverLevel.addFreshEntity(metro);
        ReluoTransportMod.LOGGER.info("Metro: spawn à {} -> addFreshEntity={}", center, added);

        if (!added) {
            return InteractionResult.FAIL;
        }

        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
