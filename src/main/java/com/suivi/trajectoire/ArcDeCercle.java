package com.suivi.trajectoire;

import java.util.Objects;

public class ArcDeCercle implements Trajectoire {
    private String nom;
    private double x0;
    private double y0;
    private double theta0;
    private double rayon;
    private double angle; // radians, signe = sens (positif = gauche/CCW)
    private double longueur;

    public ArcDeCercle(String nom, double x0, double y0, double theta0, double rayon, double angle) {
        this.nom = Objects.requireNonNullElse(nom, "Arc");
        if (rayon <= 0) throw new IllegalArgumentException("Le rayon doit être > 0");
        if (angle == 0) throw new IllegalArgumentException("L'angle ne doit pas être nul");
        this.x0 = x0;
        this.y0 = y0;
        this.theta0 = theta0;
        this.rayon = rayon;
        this.angle = angle;
        this.longueur = Math.abs(angle) * rayon;
    }

    @Override public String getNom() { return nom; }
    @Override public void setNom(String nom) { this.nom = nom; }

    public double getX0() { return x0; }
    public double getY0() { return y0; }
    public double getTheta0() { return theta0; }
    public double getRayon() { return rayon; }
    public double getAngle() { return angle; }

    public void setX0(double x0) { this.x0 = x0; }
    public void setY0(double y0) { this.y0 = y0; }
    public void setTheta0(double theta0) { this.theta0 = theta0; }

    public void setRayon(double rayon) {
        if (rayon <= 0) throw new IllegalArgumentException("Le rayon doit être > 0");
        this.rayon = rayon;
        this.longueur = Math.abs(angle) * rayon;
    }

    public void setAngle(double angle) {
        if (angle == 0) throw new IllegalArgumentException("L'angle ne doit pas être nul");
        this.angle = angle;
        this.longueur = Math.abs(angle) * rayon;
    }

    public double courbureConstante() {
        return Math.signum(angle) / rayon;
    }

    @Override
    public double longueur() {
        return longueur;
    }

    @Override
    public PointTrajectoire point(double s) {
        double ss = clampS(s);
        double k = courbureConstante();
        double dtheta = ss * k;
        double theta = theta0 + dtheta;
        double x;
        double y;
        if (Math.abs(dtheta) < 1e-9) {
            x = x0 + ss * Math.cos(theta0);
            y = y0 + ss * Math.sin(theta0);
        } else {
            // Intégrale exacte de (cos(theta0 + k*s), sin(theta0 + k*s))
            x = x0 + (Math.sin(theta) - Math.sin(theta0)) / k;
            y = y0 - (Math.cos(theta) - Math.cos(theta0)) / k;
        }
        return new PointTrajectoire(x, y, theta, k, ss);
    }

    private double clampS(double s) {
        if (s < 0) return 0;
        if (s > longueur) return longueur;
        return s;
    }

    @Override
    public String toString() {
        return String.format("Arc(%s, R=%.2f, angle=%.2f°)", nom, rayon, Math.toDegrees(angle));
    }
}
