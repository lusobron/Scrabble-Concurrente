package network;

import java.util.LinkedHashMap;
import java.util.Map;

import game.GameManager;
import model.Movimiento;
import model.Player;
import model.ResultadoMov;
import validation.WordValidator;

public class Sala {
	
	private final String id;
    private final int capacidad;
    private final GameManager partida;
    private boolean iniciada = false;
    private boolean terminada = false;
    private boolean inicioNotificado = false;
    
    // Clientes que siguen conectados a esta sala.
    private final Map<String, AtenderPeticion> clientes = new LinkedHashMap<>();
    
	public Sala(String id, int capacidad, WordValidator validator) {
		if (id == null || id.isBlank()) {
            throw new IllegalArgumentException(
                    "La sala necesita un identificador.");
        }

        if (capacidad < 1 || capacidad > 4) {
            throw new IllegalArgumentException(
                    "La capacidad debe estar entre 1 y 4.");
        }

        this.id = id;
        this.capacidad = capacidad;
        this.partida = new GameManager(validator);
    }
	
	//  Añade un jugador a la sala y lo registra en su GameManager.
	public synchronized Player anadirJugador(String nombre, AtenderPeticion cliente) {
		if (iniciada) {
            throw new IllegalStateException(
                    "La partida ya ha comenzado.");
        }

        if (clientes.size() >= capacidad) {
            throw new IllegalStateException(
                    "La sala está completa.");
        }

        if (clientes.containsKey(nombre)) {
            throw new IllegalArgumentException(
                    "El jugador ya está en esta sala.");
        }
        
        Player jugador = partida.registrarJugador(nombre);
        clientes.put(nombre, cliente);

        // Si se alcanza la capacidad, comienza la partida.
        if (clientes.size() == capacidad) {
            iniciada = true;
        }

        return jugador;

	}

	// Comprobar si la sala puede recibir más jugadores.
	public synchronized boolean puedeAdmitirJugadores(int capacidadSolicitada) {
		return this.capacidad == capacidadSolicitada 
				&& !iniciada 
				&& clientes.size() < capacidad;
	}
	
	// Comunica a los clientes si la sala sigue esperando
    // o si ya ha comenzado la partida.
	public synchronized void notificarEstadoSala() {
		if(iniciada) {
			if (!inicioNotificado) {
	            inicioNotificado = true;
	            transmitir("GAME_START");
	            transmitir(partida.obtenerEstado());	
			}
	    } else {
		    transmitir("WAITING|" + clientes.size() + "|" + capacidad);
	    }
	}
	
	// Procesa un movimiento si la partida ha empezado
	public synchronized GameManager.Procesamiento procesarMovimiento(
            String nombre, Movimiento movimiento) {
		
        if (!iniciada) {
            return new GameManager.Procesamiento(
                    ResultadoMov.rechazado("La partida todavía está esperando jugadores."),
                    partida.obtenerEstado(),
                    "",
                    0,
                    false,
                    null);
        }

        if (terminada) {
            return new GameManager.Procesamiento(
                    ResultadoMov.rechazado("La partida ya ha terminado."),
                    partida.obtenerEstado(),
                    "",
                    0,
                    true,
                    partida.getGanador());
        }

        GameManager.Procesamiento procesamiento =partida.procesarMovimiento(nombre, movimiento);
        if (procesamiento.isPartidaTerminada()) {
            terminada = true;
        }

        return procesamiento;
    }
	
	// Envia mensajes unicamente a los clientes de esta sala
	public synchronized void transmitir(String mensaje) {

        for (AtenderPeticion cliente : clientes.values()) {
            cliente.comunicar(mensaje);
        }
    }
	
	// Elimina la conexión de un jugador.
	public synchronized void eliminarJugador(String nombre) {
        AtenderPeticion cliente = clientes.remove(nombre);

        if (cliente == null) {
            return;
        }

        if (!iniciada) {
            partida.eliminarJugador(nombre);
            if (!clientes.isEmpty()) {
                transmitir("WAITING|" + clientes.size()+ "|" + capacidad);
            }
        }
    }
	
	public synchronized Player getJugador(String nombre) {
	    return partida.getJugador(nombre);
	}
	
	public synchronized boolean estaVacia() {
        return clientes.isEmpty();
    }

    public synchronized int getNumeroJugadores() {
        return clientes.size();
    }

    public int getCapacidad() {
        return capacidad;
    }

    public String getId() {
        return id;
    }

    public GameManager getPartida() {
        return partida;
    }

    public synchronized boolean estaIniciada() {
        return iniciada;
    }

    public synchronized boolean estaTerminada() {
        return terminada;
    }
}
