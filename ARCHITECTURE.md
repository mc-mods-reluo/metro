# 🏗️ Architecture technique — Mod Métro

> Issu d'une recherche multi-agents (13 agents) sur l'API NeoForge 26.1.2, avec
> vérification adversariale de chaque système. Référence pour l'implémentation.
> Voir `OBJECTIFS.md` pour la vision complète (rien n'est abandonné, tout est séquencé).

---

## ⚠️ Étape 0 (bloquante) — Vérifier les API dans les sources décompilées 26.1.2

Cette version est très récente (post-rework de rendu type 1.21.6). **Avant de coder**, confirmer dans les sources réelles :
1. Pipeline de rendu : `submit(EntityRenderState, PoseStack, SubmitNodeCollector, CameraRenderState)` vs ancien `render(..., MultiBufferSource, ...)`
2. `DeferredRegister.createEntities(...)` / `registerEntityType(...)` + `build(ResourceKey<EntityType<?>>)`
3. Persistance : `ValueInput`/`ValueOutput` et leurs helpers (`getFloatOr`/`putFloat`)
4. Compat minecart : `AbstractMinecart#getController()` → `MinecartController`
5. `defineSynchedData(SynchedEntityData.Builder)`

---

## 1. Verdict de faisabilité par système

| Système | Difficulté | Décision |
|---|---|---|
| Entité rideable | FACILE-MOYEN | Étendre `Entity`, mouvement manuel dans `tick()` |
| Portes animées | FACILE | `EntityDataAccessor<Float>` + easing cosinus client |
| Rendu multi-blocs | MOYEN-DUR | Pipeline `submit`/render-state ; attention culling |
| Rame 2 voitures | DUR | **1 seul `railProgress` scalaire** fait autorité ; voitures dérivées par offset |
| Rails courbes | DUR | `RailShape` non extensible → réseau custom (graphe + splines Bézier) |
| Compat rails vanilla | MOYEN | Entité **séparée** dérivée du minecart (V2) |
| Rails de station | MOYEN | Bloc taggé + look-ahead + machine à états |
| Intérieur marchable | TRÈS DUR | Aucun hook natif ; V1 = assis ; sol solide = V2/V3 |

**Correction clé** : le framework `tickRidden`/`getRiddenInput` n'existe que dans `LivingEntity`. En étendant `Entity`, on écrit le mouvement nous-mêmes (c'est le bon choix pour un véhicule).

---

## 2. Architecture V1

### Choix fondateurs
- **Base** : `Entity` (mouvement manuel). Overrider `getControllingPassenger()`.
- **Simulation** : 1 scalaire `double railProgress` fait autorité ; 2 voitures dérivées par offset d'arc.
- **Voie** : réseau custom (splines) ; rails vanilla = entité séparée (V2).

### Classes
**Entité** `MetroTrainEntity extends Entity`
- Données synchronisées : `RAIL_PROGRESS` (Float), `DOORS_OPENING` (Bool), `DOOR_PROGRESS` (Float), `STATE` (Int), `STATE_TIMER` (Int)
- `getControllingPassenger()`, `canBeCollidedWith()→true`, `interact()→startRiding` (serveur), `getBoundingBoxForCulling()` gonflé
- Persistance via `addAdditionalSaveData`/`readAdditionalSaveData`

**Blocs** : `MetroTrackBlock` (+BE), `StationMarkerBlock` (tag `metro:station_markers`), `CurveTrackBlock`/outil de pose
**Données monde** : `TrackNetworkSavedData` (graphe nœuds/arêtes + splines)
**Rendu** : `MetroTrainRenderState`, `MetroTrainRenderer`, `MetroTrainModel` (`setupAnim` : portes par `(1-cos(π·progress))/2`)

### Mouvement (le point dur)
En `tick()` serveur : `railProgress += vitesse` → échantillonner le chemin baké → `setPos(...)` **direct** (JAMAIS `MoverType.SELF` : sinon gravité/step/collisions = jitter + désync). Heading via tangente (2 points proches).

### Livré en V1
Rame 2 voitures sur voie custom (droites + courbes) · portes animées synchronisées · stations (machine à états MOVING→ARRIVING→DOORS_OPENING→OPEN→WAITING→CLOSING→DEPARTING) · sièges (passager assis) · crafts.

### V1 approxime explicitement
- Articulation : 2 voitures dérivées d'1 scalaire (rigide mais sans jitter)
- **Intérieur : assis seulement** (pas de marche dans la rame en mouvement)
- Compat rails vanilla : reportée V2

---

## 3. Roadmap (rien abandonné)

- **V1** — La rame roule, s'arrête, ouvre ses portes. Voie custom, stations, passagers assis. *Shippable.*
- **V2** — Compat rails vanilla (entité minecart séparée + hand-off) + sol marchable sur droites (collision AABB + héritage vélocité + re-snap façon Create).
- **V3** — Le rêve : intérieur pleinement marchable (collider OBB/SAT style Create, swept collision, correction par téléportation) + articulation cinématique complète (bogies indépendants, courbes serrées).

> Honnêteté : même Valkyrien Skies classe la collision joueur↔véhicule comme son point faible. V3 vise le niveau Create (très bon), pas la perfection absolue.

---

## 4. Risques majeurs → plans B

| Risque | Plan B |
|---|---|
| API rendu `submit` différente | Vérifier sources avant ; isoler le rendu derrière une interface |
| Hand-off spline↔vanilla très dur (V2) | Mode dégradé : sur rails vanilla = minecart simple |
| Intérieur marchable instable | Rester assis le plus longtemps ; sol solide = mouvement doux only |
| Déphasage portes | Dériver progression du `STATE_TIMER` synchronisé |
| Son de porte double-fire | Garde "ancienne valeur" + détection de front |
| Culling grande entité | `getBoundingBoxForCulling` gonflé + `clientTrackingRange` augmenté |
| Chunks non chargés sur la voie | Forcer chargement via tickets `ServerLevel` |

---

## 5. Éléments à crafter (patterns à définir)

**Voie** : `metro_track` (droit), `metro_curve_track` (courbe), `station_marker` (taggé), `terminus_marker` (optionnel)
**Items/outils** : `track_tool` (pose de courbes), `metro_train_spawn_item` (spawn rame, façon item minecart), `driver_key` (pilotage manuel, optionnel)
**Station (optionnel)** : `platform_block` (quai), `platform_door` (portes palières), `station_sign`

Chaque élément = recette + textures + modèles (+ loot tables blocs).

---

## 6. Ordre d'implémentation V1

0. **Vérifier les API** (sources décompilées) — bloquant
1. **Squelette qui bouge** : `MetroTrainEntity`, renderer minimal (cube placeholder), `tick()` qui avance `railProgress` sur un chemin codé en dur, `setPos`
2. **Portes** : `DOOR_PROGRESS` + easing + son (gain rapide, valide le pipeline)
3. **Machine à états de station** : tag + look-ahead + state machine
4. **2ᵉ voiture** : dérivée par `railProgress − offset`
5. **Voie custom + courbes + crafts** : remplacer le polyligne codé en dur par `TrackNetworkSavedData` + outil + recettes
