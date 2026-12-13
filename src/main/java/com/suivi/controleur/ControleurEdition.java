package com.suivi.controleur;

import com.suivi.trajectoire.GestionnaireTrajectoires;
import com.suivi.trajectoire.TrajectoireComposee;

/**
 * Contr?leur d?di? ? l'?dition/gestion des trajectoires (s?lection, renommage, liste).
 * L'?dition de base (ajout/suppression de morceaux) est g?r?e par ControleurSimulation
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
