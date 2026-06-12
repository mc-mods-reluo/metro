package fr.reluo.transport.entity;

import fr.reluo.transport.track.BakedPath;
import fr.reluo.transport.track.DemoTrack;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * Le métro : une entité véhicule qui suit un chemin baké (la voie), s'arrête en
 * station, ouvre/ferme ses portes, et transporte des passagers assis.
 *
 * <p><b>Principe de mouvement (crucial)</b> : on n'utilise JAMAIS la physique
 * vanilla ({@code move(MoverType.SELF, ...)}). On fait avancer un scalaire
 * {@code railProgress} (distance le long du chemin) et on appelle {@code setPos}
 * directement sur la position échantillonnée. Cela évite gravité, step-height et
 * collisions qui provoqueraient jitter et désynchronisation sur une grosse hitbox.
 *
 * <p>La 2e voiture (rame articulée) n'est PAS une entité séparée : elle est
 * dérivée du même {@code railProgress} décalé d'un offset, et rendue par le
 * renderer. Voir {@link #carPosition(double, float)}.
 */
public class MetroTrainEntity extends Entity {

    // --- Données synchronisées client <-> serveur ---
    private static final EntityDataAccessor<Float> RAIL_PROGRESS =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> DOOR_PROGRESS =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Boolean> DOORS_OPENING =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Integer> STATE =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> STATE_TIMER =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.INT);
    // Origine de la voie (point de spawn), synchronisée pour que le client bâtisse
    // exactement la même voie que le serveur.
    private static final EntityDataAccessor<Float> ORIGIN_X =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ORIGIN_Y =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<Float> ORIGIN_Z =
            SynchedEntityData.defineId(MetroTrainEntity.class, EntityDataSerializers.FLOAT);

    // --- Constantes de réglage ---
    /** Vitesse de croisière (blocs par tick). ~6 b/s à 20 tps. */
    private static final double CRUISE_SPEED = 0.3;
    /** Accélération / décélération (blocs/tick²). */
    private static final double ACCEL = 0.01;
    /** Distance à une station en deçà de laquelle on commence à freiner. */
    private static final double BRAKE_DISTANCE = 8.0;
    /** Distance d'arrêt considérée "en station". */
    private static final double STOP_EPSILON = 0.6;
    /** Durée des animations de porte (ticks). */
    private static final int DOOR_ANIM_TICKS = 25;
    /** Temps d'attente portes ouvertes en station (ticks). 5 s. */
    private static final int DWELL_TICKS = 100;
    /** Décalage entre les 2 voitures (blocs le long du chemin). */
    public static final double CAR_SPACING = 4.5;
    /** Longueur d'une voiture (pour le rendu / hitbox). */
    public static final double CAR_LENGTH = 4.0;

    // --- État interne ---
    private BakedPath path;
    private List<Double> stationDistances;
    private double currentSpeed = 0;
    private int targetStationIndex = 0;
    /** Origine de la voie de démo (point de spawn). Synchronisée + sauvegardée. */
    private boolean originSet = false;

    public MetroTrainEntity(EntityType<?> type, Level level) {
        super(type, level);
    }

    // ============================================================
    //  Données synchronisées
    // ============================================================

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        builder.define(RAIL_PROGRESS, 0.0f);
        builder.define(DOOR_PROGRESS, 0.0f);
        builder.define(DOORS_OPENING, false);
        builder.define(STATE, MetroState.MOVING.ordinal());
        builder.define(STATE_TIMER, 0);
        builder.define(ORIGIN_X, 0.0f);
        builder.define(ORIGIN_Y, 0.0f);
        builder.define(ORIGIN_Z, 0.0f);
    }

    private Vec3 getOrigin() {
        return new Vec3(entityData.get(ORIGIN_X), entityData.get(ORIGIN_Y), entityData.get(ORIGIN_Z));
    }

    public float getRailProgress() {
        return entityData.get(RAIL_PROGRESS);
    }

    /** Progression d'ouverture des portes (0 = fermées, 1 = ouvertes). Pour le rendu. */
    public float getDoorProgress() {
        return entityData.get(DOOR_PROGRESS);
    }

    public MetroState getState() {
        return MetroState.byOrdinal(entityData.get(STATE));
    }

    private void setState(MetroState s) {
        entityData.set(STATE, s.ordinal());
    }

    // ============================================================
    //  Chemin (lazy : reconstruit si absent, ex. après chargement)
    // ============================================================

    private Vec3 builtForOrigin = null;

    private void ensurePath() {
        // Côté serveur : au tout premier tick après spawn, on fige l'origine de la
        // voie sur la position actuelle (le point où le joueur a cliqué).
        if (!originSet && !level().isClientSide()) {
            Vec3 p = position();
            entityData.set(ORIGIN_X, (float) p.x);
            entityData.set(ORIGIN_Y, (float) p.y);
            entityData.set(ORIGIN_Z, (float) p.z);
            originSet = true;
        }

        Vec3 origin = getOrigin();
        // Côté client, tant que l'origine synchronisée vaut (0,0,0), on attend.
        if (level().isClientSide() && origin.lengthSqr() < 1.0e-6) {
            return;
        }
        // (Re)construit la voie si elle n'existe pas ou si l'origine a changé.
        if (path == null || builtForOrigin == null || builtForOrigin.distanceToSqr(origin) > 1.0e-6) {
            path = DemoTrack.build(origin);
            stationDistances = DemoTrack.stationDistances(path);
            builtForOrigin = origin;
        }
    }

    // ============================================================
    //  Tick principal
    // ============================================================

    @Override
    public void tick() {
        super.tick();
        try {
            ensurePath();
            if (level().isClientSide()) {
                tickClient();
            } else {
                tickServer();
            }
        } catch (Exception e) {
            // On ne laisse JAMAIS une exception de tick retirer silencieusement le
            // métro : on la logue et on continue (le métro reste visible).
            fr.reluo.transport.ReluoTransportMod.LOGGER.error("Erreur tick métro", e);
        }
    }

    /** Côté client : on ne fait qu'animer les portes en douceur vers leur cible. */
    private void tickClient() {
        animateDoors();
        // Replace l'entité à la position dérivée du railProgress synchronisé,
        // pour que la hitbox/le son suivent la voie même côté client.
        applyPathPosition(getRailProgress());
    }

    /** Côté serveur : mouvement + machine à états + animation portes. */
    private void tickServer() {
        MetroState state = getState();
        int timer = entityData.get(STATE_TIMER);

        switch (state) {
            case MOVING -> tickMoving();
            case DOORS_OPENING -> {
                entityData.set(DOORS_OPENING, true);
                if (timer >= DOOR_ANIM_TICKS) {
                    setState(MetroState.WAITING);
                    entityData.set(STATE_TIMER, 0);
                } else {
                    entityData.set(STATE_TIMER, timer + 1);
                }
            }
            case WAITING -> {
                if (timer >= DWELL_TICKS) {
                    setState(MetroState.DOORS_CLOSING);
                    entityData.set(DOORS_OPENING, false);
                    entityData.set(STATE_TIMER, 0);
                } else {
                    entityData.set(STATE_TIMER, timer + 1);
                }
            }
            case DOORS_CLOSING -> {
                if (timer >= DOOR_ANIM_TICKS) {
                    setState(MetroState.DEPARTING);
                    entityData.set(STATE_TIMER, 0);
                    advanceTargetStation();
                } else {
                    entityData.set(STATE_TIMER, timer + 1);
                }
            }
            case DEPARTING -> {
                // Petite accélération avant de repasser en MOVING
                currentSpeed = Math.min(CRUISE_SPEED, currentSpeed + ACCEL);
                moveAlong();
                setState(MetroState.MOVING);
            }
        }

        animateDoors();
    }

    /** Phase de roulage : accélère, freine à l'approche de la station cible, s'arrête. */
    private void tickMoving() {
        double progress = getRailProgress();
        double distToStation = distanceToTargetStation(progress);

        if (distToStation <= BRAKE_DISTANCE) {
            // Freinage proportionnel à la distance restante
            double desired = CRUISE_SPEED * Math.max(0.08, distToStation / BRAKE_DISTANCE);
            currentSpeed = approach(currentSpeed, desired, ACCEL);
        } else {
            currentSpeed = approach(currentSpeed, CRUISE_SPEED, ACCEL);
        }

        moveAlong();

        // Arrivé à la station ?
        if (distanceToTargetStation(getRailProgress()) <= STOP_EPSILON && currentSpeed < 0.05) {
            currentSpeed = 0;
            setState(MetroState.DOORS_OPENING);
            entityData.set(STATE_TIMER, 0);
        }
    }

    /** Avance railProgress de currentSpeed et replace l'entité. */
    private void moveAlong() {
        double p = path.normalize(getRailProgress() + currentSpeed);
        entityData.set(RAIL_PROGRESS, (float) p);
        applyPathPosition(p);
    }

    /** Place l'entité (et son orientation) à la distance p le long du chemin. */
    private void applyPathPosition(double p) {
        if (path == null) {
            return; // voie pas encore prête
        }
        Vec3 pos = path.positionAt(p);
        Vec3 tan = path.tangentAt(p);
        float yaw = (float) (Math.toDegrees(Math.atan2(-tan.x, tan.z)));
        setYRot(yaw);
        this.yRotO = yaw;
        setPos(pos.x, pos.y, pos.z);
    }

    /** Anime DOOR_PROGRESS vers sa cible (0 ou 1) de façon linéaire (easing au rendu). */
    private void animateDoors() {
        float cur = entityData.get(DOOR_PROGRESS);
        float target = entityData.get(DOORS_OPENING) ? 1.0f : 0.0f;
        float step = 1.0f / DOOR_ANIM_TICKS;
        if (cur < target) {
            cur = Math.min(target, cur + step);
        } else if (cur > target) {
            cur = Math.max(target, cur - step);
        }
        if (cur != entityData.get(DOOR_PROGRESS)) {
            entityData.set(DOOR_PROGRESS, cur);
        }
    }

    // ============================================================
    //  Stations
    // ============================================================

    private double distanceToTargetStation(double progress) {
        if (stationDistances == null || stationDistances.isEmpty()) {
            return Double.MAX_VALUE;
        }
        double target = stationDistances.get(targetStationIndex % stationDistances.size());
        double len = path.length();
        // Distance "en avant" sur la boucle (toujours positive)
        double d = target - progress;
        if (d < 0) {
            d += len;
        }
        return d;
    }

    private void advanceTargetStation() {
        if (stationDistances != null && !stationDistances.isEmpty()) {
            targetStationIndex = (targetStationIndex + 1) % stationDistances.size();
        }
    }

    // ============================================================
    //  Rendu : position d'une voiture donnée (0 = tête, 1 = queue)
    // ============================================================

    /**
     * Position interpolée d'une voiture le long du chemin, pour le rendu.
     * carIndex 0 = voiture de tête (au railProgress), 1 = voiture arrière (décalée).
     */
    public Vec3 carPosition(double railProgress, int carIndex) {
        ensurePath();
        if (path == null) {
            return position(); // voie pas encore prête (origine pas synchronisée)
        }
        double d = path.normalize(railProgress - carIndex * CAR_SPACING);
        return path.positionAt(d);
    }

    /** Yaw (degrés) d'une voiture donnée, pour orienter son modèle dans le virage. */
    public float carYaw(double railProgress, int carIndex) {
        ensurePath();
        if (path == null) {
            return getYRot();
        }
        double d = path.normalize(railProgress - carIndex * CAR_SPACING);
        Vec3 tan = path.tangentAt(d);
        return (float) Math.toDegrees(Math.atan2(-tan.x, tan.z));
    }

    // ============================================================
    //  Passagers (montée / placement)
    // ============================================================

    @Override
    public InteractionResult interact(Player player, InteractionHand hand, Vec3 location) {
        if (!level().isClientSide()) {
            player.startRiding(this);
        }
        return InteractionResult.SUCCESS;
    }

    /** Le métro est indestructible en V1 (pas de système de dégâts). */
    @Override
    public boolean hurtServer(ServerLevel level, net.minecraft.world.damagesource.DamageSource source, float amount) {
        return false;
    }

    @Override
    protected boolean canAddPassenger(Entity passenger) {
        // Plusieurs places assises (V1 : jusqu'à 6 passagers).
        return getPassengers().size() < 6;
    }

    @Override
    public boolean canBeCollidedWith(Entity other) {
        return true;
    }

    @Override
    public boolean isPickable() {
        return !isRemoved();
    }

    @Override
    protected Vec3 getPassengerAttachmentPoint(Entity passenger, net.minecraft.world.entity.EntityDimensions dimensions, float partial) {
        // Répartit les passagers sur deux rangées le long de la rame.
        int idx = getPassengers().indexOf(passenger);
        if (idx < 0) idx = 0;
        double along = -1.0 - (idx % 3) * 1.2;     // recule le long de la rame
        double side = (idx % 2 == 0) ? -0.7 : 0.7;  // gauche/droite
        return new Vec3(side, 0.4, along);
    }

    // ============================================================
    //  Persistance
    // ============================================================

    @Override
    protected void readAdditionalSaveData(ValueInput input) {
        entityData.set(RAIL_PROGRESS, input.getFloatOr("RailProgress", 0.0f));
        entityData.set(STATE, input.getIntOr("State", MetroState.MOVING.ordinal()));
        entityData.set(STATE_TIMER, input.getIntOr("StateTimer", 0));
        targetStationIndex = input.getIntOr("TargetStation", 0);
        // Restaure l'origine de la voie si elle a été sauvegardée (flag OriginSet).
        if (input.getIntOr("OriginSet", 0) == 1) {
            entityData.set(ORIGIN_X, input.getFloatOr("OriginX", 0.0f));
            entityData.set(ORIGIN_Y, input.getFloatOr("OriginY", 0.0f));
            entityData.set(ORIGIN_Z, input.getFloatOr("OriginZ", 0.0f));
            originSet = true;
        }
    }

    @Override
    protected void addAdditionalSaveData(ValueOutput output) {
        output.putFloat("RailProgress", getRailProgress());
        output.putInt("State", entityData.get(STATE));
        output.putInt("StateTimer", entityData.get(STATE_TIMER));
        output.putInt("TargetStation", targetStationIndex);
        output.putInt("OriginSet", originSet ? 1 : 0);
        output.putFloat("OriginX", entityData.get(ORIGIN_X));
        output.putFloat("OriginY", entityData.get(ORIGIN_Y));
        output.putFloat("OriginZ", entityData.get(ORIGIN_Z));
    }

    // ============================================================
    //  Helpers
    // ============================================================

    private static double approach(double current, double target, double maxStep) {
        if (current < target) {
            return Math.min(target, current + maxStep);
        }
        return Math.max(target, current - maxStep);
    }
}
