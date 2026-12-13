package com.suivi.vehicule;

public class Vehicule {
    private final ParametresVehicule parametres;
    private EtatVehicule etat;

    public Vehicule(ParametresVehicule parametres, EtatVehicule etatInitial) {
        this.parametres = parametres;
        this.etat = etatInitial;
    }

    public ParametresVehicule getParametres() { return parametres; }
    public EtatVehicule getEtat() { return etat; }
    public void setEtat(EtatVehicule etat) { this.etat = etat; }
}
