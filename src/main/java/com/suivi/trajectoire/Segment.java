package com.suivi.trajectoire;

import java.util.Objects;

public class Segment implements Trajectoire {
    private String nom;
    private double x0;
    private double y0;
    private double theta;
    private double longueur;

    public Segment(String nom, double x0, double y0, double theta, double longueur) {
        this.nom = Objects.requireNonNullElse(nom, "Segment");
        if (longueur <= 0) throw new IllegalArgumentException("La longueur du segment doit être > 0");
        this.x0 = x0;
        this.y0 = y0;
        this.theta = theta;
        this.longueur = longueur;
    }

    @Override public String getNom() { return nom; }
    @Override public void setNom(String nom) { this.nom = nom; }

    public double getX0() { return x0; }
    public double getY0() { return y0; }
    public double getTheta() { return theta; }
    public double getLongueur() { return longueur; }

    public void setX0(double x0) { this.x0 = x0; }
    public void setY0(double y0) { this.y0 = y0; }
    public void setTheta(double theta) { this.theta = theta; }
    public void setLongueur(double longueur) {
        if (longueur <= 0) throw new IllegalArgumentException("La longueur du segment doit être > 0");
        this.longueur = longueur;
    }

    @Override
    public double longueur() {
        return longueur;
    }

    @Override
    public PointTrajectoire point(double s) {
        double ss = clampS(s);
        return new PointTrajectoire(
                x0 + ss * Math.cos(theta),
                y0 + ss * Math.sin(theta),
                theta,
                0.0,
                ss
        );
    }

    private double clampS(double s) {
        if (s < 0) return 0;
        if (s > longueur) return longueur;
        return s;
    }

    @Override
    public String toString() {
        return String.format("Segment(%s, L=%.2f)", nom, longueur);
    }
}
