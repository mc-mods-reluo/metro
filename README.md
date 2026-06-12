# Reluo Transport 🚇

Un mod de véhicules pour Minecraft **26.1.2** (NeoForge). Premier véhicule : un
**métro automatique à deux voitures**, avec portes animées et arrêts en station.
D'autres véhicules suivront (avion biplace, etc.).

> mod_id interne : `reluo_transport` · repo GitHub : `reluo-transport`

## V1 (actuelle)

- 🚆 **Rame de 2 voitures** articulées qui roulent sur une voie de démo (boucle avec virages larges)
- 🤖 **100% automatique** : le métro roule, ralentit, s'arrête en station
- 🚪 **Portes animées** : s'ouvrent à l'arrêt, attendent, se referment, le métro repart
- 🪑 **Passagers assis** : clic droit sur le métro pour monter (jusqu'à 6)
- 📦 Craftable : `2 blocs de fer + 1 wagonnet` (motif wagon)

### Comment tester
1. Crafter ou prendre la **Rame de métro** (créatif → Outils & utilitaires)
2. Clic droit au sol → le métro apparaît et construit sa voie de démo (boucle)
3. Il démarre tout seul, s'arrête aux 2 stations, ouvre/ferme ses portes
4. Clic droit dessus pour monter

## Roadmap

- **V2** : compat rails vanilla + marche debout dans la rame (lignes droites)
- **V3** : intérieur pleinement marchable + articulation cinématique
- **Étape suivante** : rails posables dans le monde (droits/courbes) + bloc de station, pour remplacer la voie de démo

Voir `OBJECTIFS.md` et `ARCHITECTURE.md` pour la vision complète.

## Dev

- Build : `JAVA_HOME=<jdk17+> ./gradlew build` → `build/libs/reluo_transport-*.jar`
- Cible : Minecraft 26.1.2 / NeoForge 26.1.2.76
- Chaque push sur `main` build + publie la release `latest` (GitHub Actions) → déployée auto sur le serveur (webhook).
