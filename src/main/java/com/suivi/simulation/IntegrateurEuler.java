package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;

public class IntegrateurEuler implements Integrateur {
    @Override
    public EtatVehicule integrer(EtatVehicule etat, Commande commande, ParametresVehicule params, double dt) {
        ModeleCinematique.Derivee d = ModeleCinematique.derivee(etat, commande, params);
        EtatVehicule n = etat.copie();
        n.setX(etat.getX() + dt * d.dx());
        n.setY(etat.getY() + dt * d.dy());
        n.setTheta(normaliser(etat.getTheta() + dt * d.dtheta()));
        n.setV(commande.vCentreInertie());
        n.setDelta(commande.delta());
        n.setTemps(etat.getTemps() + dt);
        n.setSParcouru(etat.getSParcouru() + dt * d.vP());
        return n;
    }

    static double normaliser(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }
}
