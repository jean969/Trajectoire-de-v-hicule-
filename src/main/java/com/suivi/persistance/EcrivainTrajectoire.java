package com.suivi.persistance;

import com.suivi.trajectoire.ArcDeCercle;
import com.suivi.trajectoire.Segment;
import com.suivi.trajectoire.Trajectoire;
import com.suivi.trajectoire.TrajectoireComposee;

import java.io.BufferedWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;

/**
 * Format texte simple (une ligne par morceau) :
 *   TRAJECTOIRE;nom
 *   SEGMENT;nom;x0;y0;theta;longueur
 *   ARC;nom;x0;y0;theta0;rayon;angleRad
 */
public class EcrivainTrajectoire {
    public void ecrire(TrajectoireComposee trajectoire, Path fichier) throws IOException {
        try (BufferedWriter w = Files.newBufferedWriter(fichier)) {
            w.write("TRAJECTOIRE;" + escape(trajectoire.getNom()));
            w.newLine();
            for (Trajectoire t : trajectoire.getMorceaux()) {
                if (t instanceof Segment s) {
                    w.write(String.format(Locale.US, "SEGMENT;%s;%.9f;%.9f;%.9f;%.9f",
                            escape(s.getNom()), s.getX0(), s.getY0(), s.getTheta(), s.getLongueur()));
                } else if (t instanceof ArcDeCercle a) {
                    w.write(String.format(Locale.US, "ARC;%s;%.9f;%.9f;%.9f;%.9f;%.9f",
                            escape(a.getNom()), a.getX0(), a.getY0(), a.getTheta0(), a.getRayon(), a.getAngle()));
                } else {
                    w.write("INCONNU;" + escape(t.getNom()));
                }
                w.newLine();
            }
        }
    }

    private String escape(String s) {
        return s == null ? "" : s.replace(";", ",");
    }
}
