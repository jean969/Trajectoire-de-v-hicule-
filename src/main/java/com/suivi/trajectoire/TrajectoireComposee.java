package com.suivi.trajectoire;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

public class TrajectoireComposee implements Trajectoire {
    private String nom;
    private final List<Trajectoire> morceaux = new ArrayList<>();
    private int version;

    public TrajectoireComposee(String nom) {
        this.nom = Objects.requireNonNullElse(nom, "Trajectoire composée");
    }

    @Override public String getNom() { return nom; }
    @Override public void setNom(String nom) { this.nom = nom; }

    public List<Trajectoire> getMorceaux() {
        return Collections.unmodifiableList(morceaux);
    }

    /**
     * Compteur incrémenté à chaque mutation géométrique. Il permet aux vues
     * (carte, liste) de ne se rafraîchir que lorsque c'est nécessaire.
     */
    public int getVersion() {
        return version;
    }

    public void ajouter(Trajectoire t) {
        morceaux.add(Objects.requireNonNull(t));
        recalculerChainage();
    }

    public void ajouter(int index, Trajectoire t) {
        morceaux.add(index, Objects.requireNonNull(t));
        recalculerChainage();
    }

    public Trajectoire supprimer(int index) {
        Trajectoire removed = morceaux.remove(index);
        recalculerChainage();
        return removed;
    }

    public void remplacer(int index, Trajectoire t) {
        morceaux.set(index, Objects.requireNonNull(t));
        recalculerChainage();
    }

    public void vider() {
        morceaux.clear();
        version++;
    }

    public boolean estVide() {
        return morceaux.isEmpty();
    }

    @Override
    public double longueur() {
        double total = 0.0;
        for (Trajectoire t : morceaux) total += t.longueur();
        return total;
    }

    @Override
    public PointTrajectoire point(double s) {
        if (morceaux.isEmpty()) {
            return new PointTrajectoire(0, 0, 0, 0, 0);
        }
        double ss = Math.max(0, Math.min(s, longueur()));
        double cumul = 0.0;
        for (int i = 0; i < morceaux.size(); i++) {
            Trajectoire t = morceaux.get(i);
            double l = t.longueur();
            boolean last = (i == morceaux.size() - 1);
            if (ss <= cumul + l || last) {
                double localS = Math.max(0, Math.min(ss - cumul, l));
                PointTrajectoire p = t.point(localS);
                return new PointTrajectoire(p.x(), p.y(), p.theta(), p.courbure(), cumul + p.s());
            }
            cumul += l;
        }
        PointTrajectoire fin = morceaux.get(morceaux.size() - 1).pointFin();
        return new PointTrajectoire(fin.x(), fin.y(), fin.theta(), fin.courbure(), longueur());
    }

    /**
     * Rechaîne les morceaux pour assurer la continuité de position et d'orientation.
     * Le premier morceau garde son point de départ; les suivants sont alignés sur la fin du précédent.
     */
    public void recalculerChainage() {
        version++;
        if (morceaux.size() <= 1) return;
        for (int i = 1; i < morceaux.size(); i++) {
            PointTrajectoire finPrec = morceaux.get(i - 1).pointFin();
            alignerDebut(morceaux.get(i), finPrec);
        }
    }

    private void alignerDebut(Trajectoire t, PointTrajectoire ref) {
        if (t instanceof Segment seg) {
            seg.setX0(ref.x());
            seg.setY0(ref.y());
            seg.setTheta(ref.theta());
        } else if (t instanceof ArcDeCercle arc) {
            arc.setX0(ref.x());
            arc.setY0(ref.y());
            arc.setTheta0(ref.theta());
        } else if (t instanceof TrajectoireComposee comp) {
            // Aligne récursivement le premier morceau puis rechaîne
            if (!comp.morceaux.isEmpty()) {
                alignerDebut(comp.morceaux.get(0), ref);
                comp.recalculerChainage();
            }
        }
        // autres types: ignorés (à étendre si nécessaire)
    }

    public String verifierContinuite(double epsPos, double epsAngle) {
        StringBuilder sb = new StringBuilder();
        for (int i = 1; i < morceaux.size(); i++) {
            PointTrajectoire finPrec = morceaux.get(i - 1).pointFin();
            PointTrajectoire deb = morceaux.get(i).pointDepart();
            double dist = Math.hypot(finPrec.x() - deb.x(), finPrec.y() - deb.y());
            double dtheta = normaliserAngle(finPrec.theta() - deb.theta());
            if (dist > epsPos || Math.abs(dtheta) > epsAngle) {
                sb.append(String.format("Jonction %d->%d: dist=%.4f dtheta=%.4f rad%n", i - 1, i, dist, dtheta));
            }
        }
        return sb.length() == 0 ? "OK" : sb.toString();
    }

    public static double normaliserAngle(double a) {
        while (a > Math.PI) a -= 2 * Math.PI;
        while (a < -Math.PI) a += 2 * Math.PI;
        return a;
    }

    @Override
    public String toString() {
        return nom + " (" + morceaux.size() + " morceaux, L=" + String.format("%.2f", longueur()) + ")";
    }
}
