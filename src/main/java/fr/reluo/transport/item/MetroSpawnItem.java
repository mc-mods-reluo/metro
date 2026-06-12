package fr.reluo.transport.item;

import fr.reluo.transport.entity.MetroTrainEntity;
import fr.reluo.transport.registry.ModEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;

/**
 * Item qui fait apparaître un métro sur le bloc visé (façon item minecart).
 *
 * En V1, le métro spawné construit sa propre voie de démo (boucle) centrée sur
 * le point d'apparition, puis roule automatiquement.
 */
public class MetroSpawnItem extends Item {

    public MetroSpawnItem(Properties properties) {
        super(properties);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        if (!(context.getLevel() instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS; // côté client : on laisse le serveur décider
        }

        BlockPos spawnPos = context.getClickedPos().above();
        MetroTrainEntity metro = ModEntities.METRO_TRAIN.get()
                .spawn(serverLevel, spawnPos, EntitySpawnReason.SPAWN_ITEM_USE);

        if (metro == null) {
            return InteractionResult.FAIL;
        }

        if (context.getPlayer() == null || !context.getPlayer().getAbilities().instabuild) {
            context.getItemInHand().shrink(1);
        }
        return InteractionResult.SUCCESS;
    }
}
