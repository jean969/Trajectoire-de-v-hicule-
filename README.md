# TRAJECTORY LAB — Suivi de trajectoire d'un véhicule

Projet Java/Maven (JavaFX) de simulation et de visualisation du suivi de trajectoire
d'un véhicule (modèle bicyclette). L'interface est un tableau de bord télémétrique
sombre : carte interactive, analyse des erreurs en temps réel et gestionnaire de
trajectoire.

## Prérequis
- JDK 21+ (testé avec JDK 25)
- Maven 3.8+

## Lancer
```bash
mvn clean javafx:run
```

## Tests et couverture
```bash
mvn test
```
Le rapport de couverture JaCoCo est généré dans `target/site/jacoco/index.html`.

## Fonctionnalités

### Simulation
- Barre supérieure : `Démarrer`, `Pause`, `Réinitialiser`, vitesse cible vP
  (0.5–15.0 m/s), choix de l'intégrateur (RK4 recommandé, Euler) et badge de statut
  dynamique (`PRÊT`, `SIMULATION EN COURS`, `EN PAUSE`, `TERMINÉ`).
- Pas de temps fixe (20 ms) avec accumulateur : la simulation conserve la bonne
  vitesse même si le rendu varie, tout en plafonnant le rattrapage pour ne pas figer
  l'interface.
- Arrêt propre sur fin de trajectoire, saturation de braquage ou valeur numérique
  non finie.

### Carte
- Trajectoire de référence (bleu), trace réelle (vert pointillé), véhicule orienté
  (θ, roues avant φ), point P, grille métrique et échelle.
- Molette = zoom, glisser = déplacer, double-clic = recentrer.
- Le morceau sélectionné dans la liste est surligné en ambre sur la carte.
- Cache géométrique versionné : la trajectoire n'est rééchantillonnée que lorsqu'elle
  change réellement.

### Analyse
- Erreur latérale e_y (m) et erreur d'orientation e_θ (°) sur deux graphiques.
- Statistiques moyenne, maximum et RMS, calculées de façon incrémentale.
- Rafraîchissement graphique limité à environ 10 Hz pour préserver le rendu pendant
  la simulation.
- `COMPARER RK4 / EULER` : relance la trajectoire avec les deux intégrateurs et
  affiche un tableau comparatif (moyenne, maximum, RMS, nombre d'échantillons).

### Gestionnaire de trajectoire
- Ajout de segments et d'arcs de cercle avec validation des saisies (longueurs et
  rayons strictement positifs, angle non nul, rayon compatible avec le braquage
  maximal).
- Liste des morceaux, suppression du dernier morceau, nouvelle trajectoire et
  rechargement du parcours de démonstration.
- `Sauvegarder` / `Ouvrir` : persistance au format texte `.traj`
  (`TRAJECTOIRE;nom`, `SEGMENT;...`, `ARC;...`).
- `EXPORT CSV` : export des échantillons (temps, position, orientation, vitesse,
  braquage, abscisse de référence, erreurs).
- `CAPTURE PNG` : export du panneau d'analyse en image.

### Télémétrie
- Tuiles : temps, vitesse vP, position P, orientation θ, braquage φ, distance s,
  erreurs courantes et maximale, GPS estimé.
- Le statut global est centralisé : le badge de la barre supérieure et celui de la
  carte « État du véhicule » restent synchronisés.

### Raccourcis
- `Espace` : démarrer / mettre en pause
- `R` : réinitialiser

## Modèle et hypothèses
- Point P = milieu de l'essieu arrière ; G = centre d'inertie, à distance `d` de P.
- Loi de commande :
  - `delta = atan(L * kappa)`
  - `vG = vP * hypot(1, d * kappa)`
- Intégration de la pose de P avec `vP = vG / hypot(1, d * kappa_cmd)`.
- Modèle cinématique bicyclette :
  - `x' = vP * cos(theta)`
  - `y' = vP * sin(theta)`
  - `theta' = vP * tan(delta) / L`
- Le rayon de braquage minimal vaut `L / tan(delta_max)`. Un arc plus serré est
  refusé à la saisie ou signalé comme « braquage saturé » pendant la simulation.
- Les angles sont stockés en radians dans le modèle et affichés en degrés.

## Structure
- `com.suivi.trajectoire` : segments, arcs, trajectoire composée, validation
- `com.suivi.vehicule` : paramètres et état du véhicule
- `com.suivi.commande` : loi de commande (v, delta)
- `com.suivi.simulation` : modèle cinématique, intégrateurs Euler/RK4, simulateur, stats
- `com.suivi.vue` : interface JavaFX (dashboard, carte, analyses, télémétrie)
- `com.suivi.controleur` : orchestration simulation, édition, persistance, exports
- `com.suivi.persistance` : lecture/écriture `.traj` et export CSV
- `com.suivi.validation` : validation des saisies numériques
- `src/main/resources/styles.css` : thème sombre (Slate, accents bleu/vert/ambre/corail)
- `docs/architecture.md` : diagramme de classes et flux principaux

## Limites connues / pistes
- Pas encore d'annuler/rétablir sur l'édition de trajectoire.
- La comparaison RK4/Euler s'exécute de façon synchrone (suffisant pour les
  trajectoires de démonstration, à déporter dans un thread pour de très longues
  trajectoires).
- Les libellés ne sont pas encore externalisés dans un `ResourceBundle`.
