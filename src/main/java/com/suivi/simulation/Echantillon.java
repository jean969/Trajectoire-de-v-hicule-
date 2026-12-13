package com.suivi.simulation;

public record Echantillon(double temps, double x, double y, double theta, double v, double delta,
                           double sRef, double erreurLaterale, double erreurOrientation) {
}
