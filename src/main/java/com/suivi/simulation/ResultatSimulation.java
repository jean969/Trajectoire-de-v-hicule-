package com.suivi.simulation;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class ResultatSimulation {
    private final List<Echantillon> echantillons = new ArrayList<>();
    private final StatistiquesSuivi statistiques = new StatistiquesSuivi();
    private boolean braquageSature;
    private String messageArret = "";

    public void ajouter(Echantillon e) {
        echantillons.add(e);
        statistiques.ajouter(e.erreurLaterale(), e.erreurOrientation());
    }

    public List<Echantillon> getEchantillons() { return Collections.unmodifiableList(echantillons); }
    public StatistiquesSuivi getStatistiques() { return statistiques; }
    public boolean isBraquageSature() { return braquageSature; }
    public void setBraquageSature(boolean braquageSature) { this.braquageSature = braquageSature; }
    public String getMessageArret() { return messageArret; }
    public void setMessageArret(String messageArret) { this.messageArret = messageArret; }
}
