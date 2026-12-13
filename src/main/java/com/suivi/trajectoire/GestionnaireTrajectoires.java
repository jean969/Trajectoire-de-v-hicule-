package com.suivi.trajectoire;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class GestionnaireTrajectoires {
    private final Map<String, TrajectoireComposee> trajectoires = new LinkedHashMap<>();
    private String selectionnee;

    public TrajectoireComposee creer(String nom) {
        if (trajectoires.containsKey(nom)) {
            throw new IllegalArgumentException("Une trajectoire porte déjà le nom: " + nom);
        }
        TrajectoireComposee t = new TrajectoireComposee(nom);
        trajectoires.put(nom, t);
        if (selectionnee == null) selectionnee = nom;
        return t;
    }

    public Optional<TrajectoireComposee> get(String nom) {
        return Optional.ofNullable(trajectoires.get(nom));
    }

    public Optional<TrajectoireComposee> getSelectionnee() {
        return get(selectionnee);
    }

    public void selectionner(String nom) {
        if (!trajectoires.containsKey(nom)) {
            throw new IllegalArgumentException("Trajectoire inconnue: " + nom);
        }
        selectionnee = nom;
    }

    public void supprimer(String nom) {
        trajectoires.remove(nom);
        if (nom != null && nom.equals(selectionnee)) {
            selectionnee = trajectoires.isEmpty() ? null : trajectoires.keySet().iterator().next();
        }
    }

    public List<String> noms() {
        return Collections.unmodifiableList(new ArrayList<>(trajectoires.keySet()));
    }

    public List<TrajectoireComposee> toutes() {
        return Collections.unmodifiableList(new ArrayList<>(trajectoires.values()));
    }
}
