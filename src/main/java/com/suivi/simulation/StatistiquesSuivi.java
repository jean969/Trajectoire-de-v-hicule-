package com.suivi.simulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class StatistiquesSuivi {
    private double sommeErreurLaterale;
    private double sommeErreurOrientation;
    private double maxErreurLaterale;
    private int n;

    public void ajouter(double erreurLaterale, double erreurOrientation) {
        double absLat = Math.abs(erreurLaterale);
        sommeErreurLaterale += absLat;
        sommeErreurOrientation += Math.abs(erreurOrientation);
        if (absLat > maxErreurLaterale) maxErreurLaterale = absLat;
        n++;
    }

    public double getErreurLateraleMoyenne() { return n == 0 ? 0 : sommeErreurLaterale / n; }
    public double getErreurOrientationMoyenne() { return n == 0 ? 0 : sommeErreurOrientation / n; }
    public double getErreurLateraleMax() { return maxErreurLaterale; }
    public int getNombreEchantillons() { return n; }
}
