# Architecture

## Diagramme de classes (vue simplifiée)

```mermaid
classDiagram
    direction LR

    class App {
        +start(Stage)
    }

    class FenetrePrincipale {
        +afficher(TrajectoireComposee, ResultatSimulation, EtatVehicule, ParametresVehicule)
        +statutPret()
        +statutEnCours()
        +statutPause()
        +statutTermine()
    }

    class ControleurSimulation {
        -TrajectoireComposee trajectoire
        -Simulateur simulateur
        +initialiser()
        +basculer()
        +reinitialiser()
        +creerTrajectoireDemo()$
    }

    class SceneTrajectoire {
        +setDonnees(...)
        +setMorceauSelectionne(int)
        +recentrer()
        +dessiner()
    }

    class PanneauInfos {
        +maj(EtatVehicule, ResultatSimulation, ParametresVehicule)
        +setStatut(String)
    }

    class PanneauAnalyse {
        +maj(ResultatSimulation)
    }

    class GraphiqueSerie {
        +maj(List~Echantillon~, ToDoubleFunction)
    }

    class Trajectoire {
        <<interface>>
        +longueur() double
        +point(double) PointTrajectoire
    }

    class TrajectoireComposee {
        -List~Trajectoire~ morceaux
        -int version
        +ajouter(Trajectoire)
        +supprimer(int)
        +recalculerChainage()
        +getVersion() int
    }

    class Segment
    class ArcDeCercle
    class PointTrajectoire {
        <<record>>
    }

    class Simulateur {
        +pas() StepResult
        +simulerComplet() ResultatSimulation
    }

    class Integrateur {
        <<interface>>
        +integrer(...)
    }
    class IntegrateurEuler
    class IntegrateurRK4

    class LoiCommandeReference
    class ModeleCinematique {
        <<utility>>
        +derivee(...)
    }

    class Vehicule
    class EtatVehicule
    class ParametresVehicule

    class ResultatSimulation {
        +ajouter(Echantillon)
        +getEchantillons()
        +getStatistiques()
    }
    class Echantillon {
        <<record>>
    }
    class StatistiquesSuivi

    class EcrivainTrajectoire
    class LecteurTrajectoire
    class ExportateurCSV
    class ValidateurSaisie

    App --> FenetrePrincipale
    App --> ControleurSimulation
    ControleurSimulation --> Simulateur
    ControleurSimulation --> FenetrePrincipale
    ControleurSimulation --> EcrivainTrajectoire
    ControleurSimulation --> LecteurTrajectoire
    ControleurSimulation --> ExportateurCSV
    ControleurSimulation --> ValidateurSaisie

    FenetrePrincipale *-- SceneTrajectoire
    FenetrePrincipale *-- PanneauInfos
    FenetrePrincipale *-- PanneauAnalyse
    PanneauAnalyse *-- GraphiqueSerie

    Simulateur --> Trajectoire
    Simulateur --> Vehicule
    Simulateur --> Integrateur
    Simulateur --> LoiCommandeReference
    Simulateur --> ResultatSimulation
    Simulateur --> ModeleCinematique

    IntegrateurEuler ..|> Integrateur
    IntegrateurRK4 ..|> Integrateur
    Vehicule --> EtatVehicule
    Vehicule --> ParametresVehicule

    TrajectoireComposee ..|> Trajectoire
    Segment ..|> Trajectoire
    ArcDeCercle ..|> Trajectoire
    TrajectoireComposee o-- Trajectoire
    Trajectoire --> PointTrajectoire

    ResultatSimulation o-- Echantillon
    ResultatSimulation --> StatistiquesSuivi
```

## Flux d'une simulation

```mermaid
sequenceDiagram
    participant U as Utilisateur
    participant C as ControleurSimulation
    participant T as AnimationTimer
    participant S as Simulateur
    participant I as Integrateur
    participant V as FenetrePrincipale

    U->>C: Démarrer (ou Espace)
    C->>V: statutEnCours()
    C->>T: start()
    loop Chaque frame
        T->>C: handle(now)
        C->>S: pas() (accumulateur dt = 20 ms)
        S->>I: integrer(etat, commande, params, dt)
        I-->>S: nouvel état
        S-->>C: StepResult
        C->>V: afficher(trajectoire, résultat, état, params)
        V->>V: carte + télémétrie + analyse (10 Hz)
    end
    S-->>C: termine = true
    C->>V: statutTermine()
```

## Choix de conception

- **MVC sans FXML** : la vue est construite en Java, le style est isolé dans
  `styles.css`, le contrôleur orchestre le moteur sans le modifier.
- **Moteur inchangé** : les équations cinématiques, les intégrateurs et la loi de
  commande restent la référence du sujet. Les ajouts se limitent à des garde-fous
  (validation d'entrée, détection de valeurs non finies) et à la présentation.
- **Version de trajectoire** : `TrajectoireComposee.version` sert de clé de cache à
  la carte et à la liste, ce qui évite les reconstructions inutiles.
- **Statistiques incrémentales** : `PanneauAnalyse` n'accumule que les nouveaux
  échantillons et ne redessine les graphiques qu'à environ 10 Hz.
- **Statut centralisé** : `FenetrePrincipale.statut*()` met à jour à la fois le badge
  de la barre supérieure et celui de la carte « État du véhicule ».
- **Persistance simple** : format texte lisible, indépendant de JavaFX, testé par un
  aller-retour dans `PersistanceTest`.
