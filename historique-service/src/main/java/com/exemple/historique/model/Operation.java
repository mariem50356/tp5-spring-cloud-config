package com.exemple.historique.model;

import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

/**
 * Operation de l'historique. Le client fournit operateur, a et b ;
 * le serveur calcule id et resultat. Constructeurs et accesseurs generes par Lombok.
 */
@Getter @Setter @NoArgsConstructor @AllArgsConstructor @ToString
public class Operation {
    private int id;
    private String operateur; // somme, soustraction, produit ou division
    private int a;
    private int b;
    private double resultat;
}
