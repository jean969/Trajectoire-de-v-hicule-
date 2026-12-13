package com.suivi.controleur;

import com.suivi.trajectoire.GestionnaireTrajectoires;
import com.suivi.trajectoire.TrajectoireComposee;

/**
 * Contrôleur dédié à l'édition/gestion des trajectoires (sélection, renommage, liste).
 * L'édition de base (ajout/suppression de morceaux) est gérée par ControleurSimulation
 * pour garder la synchronisation simulation <-> affichage simple.
 */
public class ControleurEdition {
    private final GestionnaireTrajectoires gestionnaire = new GestionnaireTrajectoires();

    public GestionnaireTrajectoires getGestionnaire() {
        return gestionnaire;
    }

    public TrajectoireComposee creer(String nom) {
        return gestionnaire.creer(nom);
    }

    public void selectionner(String nom) {
        gestionnaire.selectionner(nom);
    }

    public void supprimer(String nom) {
        gestionnaire.supprimer(nom);
    }
}
