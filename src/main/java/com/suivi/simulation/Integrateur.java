package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;

public interface Integrateur {
    EtatVehicule integrer(EtatVehicule etat, Commande commande, ParametresVehicule params, double dt);
}
