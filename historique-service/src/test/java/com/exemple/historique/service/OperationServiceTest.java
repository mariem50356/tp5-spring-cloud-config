package com.exemple.historique.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.exemple.historique.model.Operation;
import org.junit.jupiter.api.Test;

class OperationServiceTest {

    private final OperationService service = new OperationService();

    @Test
    void ajouterAttribueDesIdentifiantsSuccessifs() {
        Operation o1 = service.ajouter(new Operation(0, "somme", 8, 2, 10));
        Operation o2 = service.ajouter(new Operation(0, "produit", 6, 7, 42));
        assertEquals(1, o1.getId());
        assertEquals(2, o2.getId());
        assertEquals(2, service.lister().size());
    }

    @Test
    void listerRetourneLesOperationsTrieesParId() {
        service.ajouter(new Operation(0, "somme", 1, 1, 2));
        service.ajouter(new Operation(0, "somme", 2, 2, 4));
        service.ajouter(new Operation(0, "somme", 3, 3, 6));
        assertEquals(1, service.lister().get(0).getId());
        assertEquals(3, service.lister().get(2).getId());
    }

    @Test
    void lireRetourneNullSiIdInconnu() {
        assertNull(service.lire(99));
        assertFalse(service.existe(99));
    }

    @Test
    void remplacerConserveLIdentifiant() {
        service.ajouter(new Operation(0, "produit", 6, 7, 42));
        service.remplacer(1, new Operation(0, "somme", 6, 7, 13));
        Operation op = service.lire(1);
        assertNotNull(op);
        assertEquals(1, op.getId());
        assertEquals("somme", op.getOperateur());
    }

    @Test
    void supprimerRetourneNullSiIdInconnu() {
        service.ajouter(new Operation(0, "somme", 1, 1, 2));
        assertNotNull(service.supprimer(1));
        assertNull(service.supprimer(1));
        assertTrue(service.lister().isEmpty());
    }
}
