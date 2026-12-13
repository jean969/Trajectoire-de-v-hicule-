package com.suivi.simulation;

import com.suivi.commande.Commande;
import com.suivi.commande.LoiCommande;
import com.suivi.trajectoire.PointTrajectoire;
import com.suivi.trajectoire.Trajectoire;
import com.suivi.vehicule.EtatVehicule;
import com.suivi.vehicule.ParametresVehicule;
import com.suivi.vehicule.Vehicule;

public class Simulateur {
    private final Vehicule vehicule;
    private final Trajectoire trajectoire;
    private final LoiCommande loiCommande;
    private Integrateur integrateur;
    private double dt;
    private double vPConsigne;
    private ResultatSimulation resultat = new ResultatSimulation();
    private boolean termine;

    public Simulateur(Vehicule vehicule, Trajectoire trajectoire, LoiCommande loiCommande,
                      Integrateur integrateur, double dt, double vPConsigne) {
        if (vehicule == null) throw new IllegalArgumentException("Le véhicule est obligatoire");
        if (trajectoire == null) throw new IllegalArgumentException("La trajectoire est obligatoire");
        if (loiCommande == null) throw new IllegalArgumentException("La loi de commande est obligatoire");
        if (integrateur == null) throw new IllegalArgumentException("L'intégrateur est obligatoire");
        verifierDt(dt);
        verifierVitesse(vPConsigne);
        this.vehicule = vehicule;
        this.trajectoire = trajectoire;
        this.loiCommande = loiCommande;
        this.integrateur = integrateur;
        this.dt = dt;
        this.vPConsigne = vPConsigne;
        reinitialiser();
    }

    private static void verifierDt(double dt) {
        if (!Double.isFinite(dt) || dt <= 0) {
            throw new IllegalArgumentException("Le pas d'intégration dt doit être > 0 et fini");
        }
    }

    private static void verifierVitesse(double vP) {
        if (!Double.isFinite(vP) || vP < 0) {
            throw new IllegalArgumentException("La vitesse cible vP doit être >= 0 et finie");
        }
    }

    public final void reinitialiser() {
        PointTrajectoire p0 = trajectoire.pointDepart();
        EtatVehicule e = new EtatVehicule(p0.x(), p0.y(), p0.theta());
        e.setSParcouru(0.0);
        e.setTemps(0.0);
        e.setV(0.0);
        e.setDelta(0.0);
        vehicule.setEtat(e);
        resultat = new ResultatSimulation();
        termine = trajectoire.longueur() <= 0;
    }

    public StepResult pas() {
        if (termine) return new StepResult(vehicule.getEtat(), true);
        EtatVehicule etat = vehicule.getEtat();
        double sRef = Math.min(etat.getSParcouru(), trajectoire.longueur());
        PointTrajectoire ref = trajectoire.point(sRef);

        Commande brute = loiCommande.calculer(ref.courbure(), vPConsigne,
                vehicule.getParametres().getEmpattement(),
                vehicule.getParametres().getDistanceCentreInertie());
        Commande cmd = brute.saturee(vehicule.getParametres().getVMax(),
                vehicule.getParametres().getDeltaMax());
        if (Math.abs(brute.delta()) > vehicule.getParametres().getDeltaMax() + 1e-9) {
            resultat.setBraquageSature(true);
        }

        EtatVehicule suivant = integrateur.integrer(etat, cmd, vehicule.getParametres(), dt);
        if (!etatFini(suivant)) {
            termine = true;
            resultat.setMessageArret("Arrêt numérique (valeur non finie)");
            return new StepResult(etat, true);
        }
        vehicule.setEtat(suivant);

        double erreurLaterale = erreurLaterale(suivant, ref);
        double erreurOrientation = normaliserAngle(suivant.getTheta() - ref.theta());
        resultat.ajouter(new Echantillon(suivant.getTemps(), suivant.getX(), suivant.getY(), suivant.getTheta(),
                suivant.getV(), suivant.getDelta(), sRef, erreurLaterale, erreurOrientation));

        if (suivant.getSParcouru() >= trajectoire.longueur() - 1e-6) {
            termine = true;
            resultat.setMessageArret("Fin de trajectoire atteinte");
        }
        return new StepResult(suivant, termine);
    }

    public ResultatSimulation simulerComplet() {
        int garde = 0;
        int max = (int) (Math.max(1.0, trajectoire.longueur()) / Math.max(0.1, Math.abs(vPConsigne)) / dt) + 100000;
        while (!termine && garde < max) {
            pas();
            garde++;
        }
        if (!termine) {
            resultat.setMessageArret("Arrêt sécurité (itérations max)");
            termine = true;
        }
        return resultat;
    }

    public static double erreurLaterale(EtatVehicule etat, PointTrajectoire ref) {
        double dx = etat.getX() - ref.x();
        double dy = etat.getY() - ref.y();
        // projection sur la normale gauche (-sin(theta), cos(theta))
        return -Math.sin(ref.theta()) * dx + Math.cos(ref.theta()) * dy;
    }

    public static double normaliserAngle(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }

    private static boolean etatFini(EtatVehicule e) {
        return Double.isFinite(e.getX())
                && Double.isFinite(e.getY())
                && Double.isFinite(e.getTheta())
                && Double.isFinite(e.getV())
                && Double.isFinite(e.getDelta())
                && Double.isFinite(e.getTemps())
                && Double.isFinite(e.getSParcouru());
    }

    public Vehicule getVehicule() { return vehicule; }
    public Trajectoire getTrajectoire() { return trajectoire; }
    public ResultatSimulation getResultat() { return resultat; }
    public boolean isTermine() { return termine; }
    public void setIntegrateur(Integrateur integrateur) {
        if (integrateur == null) throw new IllegalArgumentException("L'intégrateur est obligatoire");
        this.integrateur = integrateur;
    }

    public void setDt(double dt) {
        verifierDt(dt);
        this.dt = dt;
    }

    public void setvPConsigne(double vPConsigne) {
        verifierVitesse(vPConsigne);
        this.vPConsigne = vPConsigne;
    }
    public double getDt() { return dt; }
    public double getvPConsigne() { return vPConsigne; }
    public Integrateur getIntegrateur() { return integrateur; }

    public record StepResult(EtatVehicule etat, boolean termine) {}
}
