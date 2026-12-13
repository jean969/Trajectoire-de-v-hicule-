package com.suivi.commande;

/**
 * Loi fournie par le sujet :
 *   delta = atan(L * kappa)
 *   v     = vP * hypot(1, d * kappa)   (vitesse du centre d'inertie)
 */
public class LoiCommandeReference implements LoiCommande {
    @Override
    public Commande calculer(double kappa, double vP, double L, double d) {
        double delta = Math.atan(L * kappa);
        double v = vP * Math.hypot(1.0, d * kappa);
        return new Commande(v, delta);
    }
}
