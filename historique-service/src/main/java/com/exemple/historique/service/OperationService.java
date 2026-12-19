package com.exemple.historique.service;

import com.exemple.historique.model.Operation;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;
import org.springframework.stereotype.Service;

/**
 * Stockage en memoire des operations (pas de base de donnees : l'historique est perdu a
 * chaque arret et la numerotation repart de 1). Un @Service est un singleton : des attributs
 * ordinaires suffisent ; les structures concurrentes protegent les acces simultanes.
 */
@Service
public class OperationService {

    private final Map<Integer, Operation> operations = new ConcurrentHashMap<>();
    private final AtomicInteger compteur = new AtomicInteger(0);

    /** Attribue le prochain identifiant, enregistre l'operation et la retourne. */
    public Operation ajouter(Operation op) {
        op.setId(compteur.incrementAndGet());
        operations.put(op.getId(), op);
        return op;
    }

    /** Toutes les operations, triees par identifiant. */
    public List<Operation> lister() {
        List<Operation> liste = new ArrayList<>(operations.values());
        liste.sort(Comparator.comparingInt(Operation::getId));
        return liste;
    }

    /** L'operation d'identifiant id, ou null si elle n'existe pas. */
    public Operation lire(int id) {
        return operations.get(id);
    }

    public boolean existe(int id) {
        return operations.containsKey(id);
    }

    /** Remplace l'operation d'identifiant id (l'identifiant est conserve). */
    public void remplacer(int id, Operation op) {
        op.setId(id);
        operations.put(id, op);
    }

    /** Supprime et retourne l'operation, ou null si l'identifiant n'existait pas. */
    public Operation supprimer(int id) {
        return operations.remove(id);
    }
}
