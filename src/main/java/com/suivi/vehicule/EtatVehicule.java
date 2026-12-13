package com.suivi.vehicule;

public class EtatVehicule {
    private double x;      // position du point P (m)
    private double y;
    private double theta;  // orientation (rad)
    private double v;      // vitesse du centre d'inertie (m/s)
    private double delta;  // angle de braquage (rad)
    private double temps;  // s
    private double sParcouru; // abscisse curviligne parcourue (m)

    public EtatVehicule(double x, double y, double theta) {
        this.x = x;
        this.y = y;
        this.theta = theta;
    }

    public EtatVehicule copie() {
        EtatVehicule e = new EtatVehicule(x, y, theta);
        e.v = v;
        e.delta = delta;
        e.temps = temps;
        e.sParcouru = sParcouru;
        return e;
    }

    public double getX() { return x; }
    public double getY() { return y; }
    public double getTheta() { return theta; }
    public double getV() { return v; }
    public double getDelta() { return delta; }
    public double getTemps() { return temps; }
    public double getSParcouru() { return sParcouru; }

    public void setX(double x) { this.x = x; }
    public void setY(double y) { this.y = y; }
    public void setTheta(double theta) { this.theta = theta; }
    public void setV(double v) { this.v = v; }
    public void setDelta(double delta) { this.delta = delta; }
    public void setTemps(double temps) { this.temps = temps; }
    public void setSParcouru(double sParcouru) { this.sParcouru = sParcouru; }
}
