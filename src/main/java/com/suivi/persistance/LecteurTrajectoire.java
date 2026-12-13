package com.suivi.persistance;

import com.suivi.trajectoire.ArcDeCercle;
import com.suivi.trajectoire.Segment;
import com.suivi.trajectoire.TrajectoireComposee;

import java.io.BufferedReader;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public class LecteurTrajectoire {
    public TrajectoireComposee lire(Path fichier) throws IOException {
        try (BufferedReader r = Files.newBufferedReader(fichier)) {
            String line = r.readLine();
            if (line == null) throw new IOException("Fichier vide");
            String[] head = line.split(";", -1);
            if (!"TRAJECTOIRE".equals(head[0]) || head.length < 2) {
                throw new IOException("Format invalide (entête TRAJECTOIRE attendu)");
            }
            TrajectoireComposee t = new TrajectoireComposee(head[1].trim());
            String l;
            while ((l = r.readLine()) != null) {
                l = l.trim();
                if (l.isEmpty() || l.startsWith("#")) continue;
                String[] p = l.split(";", -1);
                switch (p[0]) {
                    case "SEGMENT" -> {
                        if (p.length < 6) throw new IOException("Ligne SEGMENT invalide: " + l);
                        t.ajouter(new Segment(p[1], d(p[2]), d(p[3]), d(p[4]), d(p[5])));
                    }
                    case "ARC" -> {
                        if (p.length < 7) throw new IOException("Ligne ARC invalide: " + l);
                        t.ajouter(new ArcDeCercle(p[1], d(p[2]), d(p[3]), d(p[4]), d(p[5]), d(p[6])));
                    }
                    default -> { /* ignore */ }
                }
            }
            t.recalculerChainage();
            return t;
        }
    }

    private double d(String s) {
        return Double.parseDouble(s.trim());
    }
}
