package com.exemple.calcul.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import org.junit.jupiter.api.Test;

class CalculatriceTest {

    private final Calculatrice calculatrice = new Calculatrice();

    @Test
    void somme() {
        assertEquals(5, calculatrice.somme(2, 3));
    }

    @Test
    void soustraction() {
        assertEquals(6, calculatrice.soustraction(10, 4));
    }

    @Test
    void produit() {
        assertEquals(42, calculatrice.produit(6, 7));
    }

    @Test
    void divisionDecimale() {
        assertEquals(3.5, calculatrice.division(7, 2));
    }

    @Test
    void divisionParZeroLeveUneException() {
        ArithmeticException e = assertThrows(ArithmeticException.class, () -> calculatrice.division(7, 0));
        assertEquals("Division par 0 impossible", e.getMessage());
    }
}
