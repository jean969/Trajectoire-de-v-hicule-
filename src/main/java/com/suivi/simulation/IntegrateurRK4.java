package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;

public class IntegrateurRK4 implements Integrateur {
    @Override
    public EtatVehicule integrer(EtatVehicule etat, Commande commande, ParametresVehicule params, double dt) {
        ModeleCinematique.Derivee k1 = ModeleCinematique.derivee(etat, commande, params);

        EtatVehicule e2 = etat.copie();
        e2.setX(etat.getX() + dt / 2.0 * k1.dx());
        e2.setY(etat.getY() + dt / 2.0 * k1.dy());
        e2.setTheta(etat.getTheta() + dt / 2.0 * k1.dtheta());
        ModeleCinematique.Derivee k2 = ModeleCinematique.derivee(e2, commande, params);

        EtatVehicule e3 = etat.copie();
        e3.setX(etat.getX() + dt / 2.0 * k2.dx());
        e3.setY(etat.getY() + dt / 2.0 * k2.dy());
        e3.setTheta(etat.getTheta() + dt / 2.0 * k2.dtheta());
        ModeleCinematique.Derivee k3 = ModeleCinematique.derivee(e3, commande, params);

        EtatVehicule e4 = etat.copie();
        e4.setX(etat.getX() + dt * k3.dx());
        e4.setY(etat.getY() + dt * k3.dy());
        e4.setTheta(etat.getTheta() + dt * k3.dtheta());
        ModeleCinematique.Derivee k4 = ModeleCinematique.derivee(e4, commande, params);

        EtatVehicule n = etat.copie();
        n.setX(etat.getX() + dt / 6.0 * (k1.dx() + 2 * k2.dx() + 2 * k3.dx() + k4.dx()));
        n.setY(etat.getY() + dt / 6.0 * (k1.dy() + 2 * k2.dy() + 2 * k3.dy() + k4.dy()));
        n.setTheta(IntegrateurEuler.normaliser(etat.getTheta() + dt / 6.0 * (k1.dtheta() + 2 * k2.dtheta() + 2 * k3.dtheta() + k4.dtheta())));
        n.setV(commande.vCentreInertie());
        n.setDelta(commande.delta());
        n.setTemps(etat.getTemps() + dt);
        double vPMoy = (k1.vP() + 2 * k2.vP() + 2 * k3.vP() + k4.vP()) / 6.0;
        n.setSParcouru(etat.getSParcouru() + dt * vPMoy);
        return n;
    }
}
