package network;

import java.util.ArrayList;
import java.util.List;

import model.Player;
import validation.WordValidator;

public class GestorSalas {

    private final List<Sala> salas = new ArrayList<>();
    private final WordValidator validator;
    private int siguienteId = 1;

    public GestorSalas(WordValidator validator) {
        if (validator == null) {
            throw new IllegalArgumentException("El diccionario es obligatorio.");
        }
        this.validator = validator;
    }

    
    // Busca una sala disponible para el número de jugadores indicado.
    // Si no existe ninguna, crea una nueva.
    public synchronized Sala unirseASala(
            int capacidad, String nombre, AtenderPeticion cliente) {

        if (capacidad < 1 || capacidad > 4) {
            throw new IllegalArgumentException("El número de jugadores debe estar entre 1 y 4.");
        }

        // Primero buscamos una sala compatible.
        for (Sala sala : salas) {
            if (sala.puedeAdmitirJugadores(capacidad)) {
                sala.anadirJugador(nombre, cliente);
                return sala;
            }
        }

        // No hay ninguna sala disponible: creamos una nueva.
        String id = "SALA-" + siguienteId++;
        Sala nuevaSala = new Sala(id, capacidad, validator);
        
        nuevaSala.anadirJugador(nombre, cliente);
        salas.add(nuevaSala);

        return nuevaSala;
    }

    // Elimina a un jugador de su sala.
    // Si la sala se queda vacía, la elimina del gestor.
    public synchronized void eliminarJugador(
            Sala sala, String nombre) {

        if (sala == null) {
            return;
        }

        sala.eliminarJugador(nombre);

        if (sala.estaVacia()) {
            salas.remove(sala);
        }
    }

    // Devuelve cuántas salas existen actualmente.
    public synchronized int getNumeroSalas() {
        return salas.size();
    }

    // Devuelve cuántas salas están esperando jugadores.
    public synchronized int getNumeroSalasEsperando() {
        int cantidad = 0;
        for (Sala sala : salas) {
            if (!sala.estaIniciada()) {
                cantidad++;
            }
        }
        return cantidad;
    }
}
