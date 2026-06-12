# 🚇 Mod Metro — Objectifs & Vision

> Fichier de référence : **TOUS** les objectifs du projet, même ceux repoussés à plus tard.
> On itère après chaque test, mais on n'abandonne jamais un objectif — on le séquence.
> Stack : Minecraft 26.1.2 / NeoForge 26.1.2.76.

---

## 🎯 Vision globale : MOD DE TRANSPORTS

Un ensemble de véhicules de transport pour Minecraft :
- 🚇 **Métro / tram / train** (le premier qu'on construit)
- ✈️ **Avion biplace** (prévu)
- 🚙 D'autres véhicules plus tard

---

## 🚇 Le Métro — cahier des charges complet

### Matériel roulant
- [ ] **Double-rame** : 2 wagons **liés** (train articulé qui se suit sur les rails)
- [ ] Beau modèle (rendu soigné, pas un cube)
- [ ] Le métro **avance tout seul** tant qu'il n'atteint pas une station

### Embarquement & intérieur
- [ ] **Entrée aisée** : monter dans le métro facilement (entrée à ~½ bloc de hauteur, à affiner)
- [ ] **Intérieur marchable** : on se déplace **librement** à l'intérieur (pas juste assis) — ⚠️ objectif le + dur techniquement
- [ ] Déplacement aisé dans la rame en mouvement

### Portes
- [ ] **Portes animées** qui s'ouvrent et se ferment
- [ ] Ouverture **en station**, fermeture **avant départ**

### Rails
- [ ] Roule sur les **rails vanilla** de Minecraft
- [ ] **1 rail central** : le métro suit un seul rail au centre et déborde visuellement de chaque côté (modèle monorail élargi, façon MTR)
- [ ] **Rails custom** permettant des **virages plus larges** que le 90°/bloc vanilla
- [ ] **Rail de station** (nouveau bloc) : le métro le détecte et s'y arrête

### Logique de station (machine à états)
- [ ] Le métro **roule** jusqu'à détecter un rail de station
- [ ] Il **s'arrête** à la station
- [ ] Il **ouvre ses portes**
- [ ] Il **attend** un temps donné (paramétrable)
- [ ] Il **referme ses portes**
- [ ] Il **repart**

### Crafts
- [ ] Recettes de craft pour **TOUS** les nouveaux éléments :
  - le(s) wagon(s) de métro
  - le rail courbe custom
  - le rail de station
  - (tout autre item/bloc ajouté)
- 💬 L'utilisateur peut fournir des patterns de craft « cool » si besoin — le lui demander en cas de doute.

---

## ✈️ Avion biplace (prévu, pas encore commencé)
- [ ] Avion 2 places
- [ ] Vol contrôlable
- [ ] (détails à définir le moment venu)

---

## 📐 Principe de travail
- **V1 = MVP solide** qui tourne et se teste, SANS perdre de vue la liste ci-dessus.
- On **itère** après chaque test en jeu.
- Ce qui est trop dur pour V1 (intérieur marchable parfait, articulation parfaite) est
  **approximé en V1** puis **amélioré** en V2/V3 — jamais supprimé.
- Le détail V1/V2/V3 par système sera dans `ARCHITECTURE.md` (issu de la recherche technique).

---

## ✅ Décisions actées (V1)
- Rame = **2 wagons liés** (articulés, dérivés d'1 seul `railProgress`)
- **1 rail central**, métro à cheval
- Pilotage V1 = **100% automatique** (façon vrai métro, sans conducteur)
- Portes animées + machine à états de station (V1)
- Voie **custom** avec virages larges (V1) ; rails vanilla → V2
- Passager **assis** (V1) ; intérieur marchable → V3

## 📌 Suivi des versions

| Version | Contenu | État |
|---|---|---|
| **V1** | Rame 2 voitures auto sur voie custom (virages larges) + stations (stop/portes/attente/repart) + portes animées + passager assis + crafts | 🔨 en cours |
| **V2** | Compat rails vanilla (entité minecart séparée + hand-off) + sol marchable sur droites | 📋 roadmap |
| **V3** | Intérieur pleinement marchable (collider style Create) + articulation cinématique complète | 📋 roadmap |
