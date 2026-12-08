package game;


import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import model.Direccion;
import model.Ficha;
import model.Movimiento;
import model.Player;
import model.ResultadoMov;
import model.Tablero;
import validation.WordValidator;

public class GameManager {
	
	private final Tablero tablero = new Tablero();
	private final WordValidator validator;
	private final Map<String, Player> jugadores = new LinkedHashMap<>();
	
	// Distribución de letras para los atriles iniciales.
//    private static final String CONTENIDO_BOLSA =
//            "AAAAAAAAEEEEEEEEEEEEIIIIIIII" +
//            "OOOOOOO" +
//            "UUUU" +
//            "BBBBCCDDDDFFGGHH" +
//            "LLLMMMMNNNNÑ" +
//            "PPQRRRRRSSSSTTTTTTVVYY";
	
	private static final String CONTENIDO_BOLSA =
	        "CAMINOSOLARETUD";
    
    private final List<Character> bolsa = new ArrayList<>();
    private boolean partidaTerminada = false;
    private String ganador;
    
    
    public GameManager(WordValidator validator) {
    	this.validator = validator;
    	for (char letra : CONTENIDO_BOLSA.toCharArray()) {
    		bolsa.add(letra);
    	}
    	Collections.shuffle(bolsa);
    }
    
    public synchronized Player registrarJugador(String nombre) {
    	if (partidaTerminada) {
            throw new IllegalStateException("La partida ya ha terminado.");
    	}
    	if (jugadores.containsKey(nombre)) {
            throw new IllegalArgumentException("El jugador ya está registrado.");
        }
    	
    	Player jugador = new Player(nombre, "");
    	jugadores.put(nombre, jugador);
    	reponerAtril(jugador);
    	return jugador;
    }
    
    public synchronized void eliminarJugador(String nombre) {
    	// Si la partida ha terminado, se conservan los jugadores
        if (partidaTerminada) {
            return;
        }
        jugadores.remove(nombre);
    }
    
    public synchronized Procesamiento procesarMovimiento(String nombre, Movimiento mov) {
    	Player jugador = jugadores.get(nombre);
    	
    	if (partidaTerminada) {
    		return new Procesamiento(
    				ResultadoMov.rechazado("La partida ya ha terminado."),
    				obtenerEstado(), 
    				jugador == null ? "" : jugador.mostrarAtril(),
    				0, 
    				true, 
    				ganador);
    	}
		if (jugador == null) {
			return new Procesamiento(
					ResultadoMov.rechazado("El jugador no está registrado."),
					obtenerEstado(), "", 0, false, null);
		}
    	
		// Intentar realizar movimiento
    	ResultadoMov resultado = tablero.realizarMovimiento(mov, jugador, validator);
    	
    	int fichasRobadas = 0;
    	
    	// Robar solo si el movimiento es aceptado
    	if (resultado.esAceptado()) {
    		
    		// Reponer atril si quedan fichas en la bolsa
    		fichasRobadas = reponerAtril(jugador);
    		
    		// La partida acaba si la bolsa se vacía y un jugador se queda sin fichas
    		if (bolsa.isEmpty() && jugador.tieneAtrilVacio()) {
    			finalizarPartida(jugador);
    		}
    	}
    	return new Procesamiento(resultado, obtenerEstado(), jugador.mostrarAtril(),
    			fichasRobadas, partidaTerminada, ganador);
    }
    
    // Reparte fichas hasta completar 7 o hasya que se acabe la bolsa
    private int reponerAtril(Player jugador) {
    	int robadas = 0;
    	while (jugador.getNumeroFichas() < 7 && !bolsa.isEmpty()) {
    		char letra = bolsa.remove(bolsa.size() - 1);
    		jugador.anadirFicha(letra);
    		robadas++;
    	}
    	return robadas;
    }
    
    // Aplicar ajuste de puntuaciones al finalizar la partida
    private void finalizarPartida(Player jugadorQueTermina) {
    	if (partidaTerminada) {
    		return;
    	}
    	
    	// Calcular puntos de las fichas de los atriles de los otros jugadores
    	for (Player jugador : jugadores.values()) {
            if (jugador == jugadorQueTermina) {
                continue;
            }
            // Cada jugador pierde los puntos de las fichas de su atril
            int puntosAtril = calcularPuntosAtril(jugador);
            jugador.restarPuntuacion(puntosAtril);
        }

    	// La partida termina
    	partidaTerminada = true;
    	
    	// El ganador es el que más puntos tiene
    	ganador = calcularGanador();
    }
    
    // Calcula el valor total de las fichas de un atril
    private int calcularPuntosAtril(Player jugador) {
    	int puntos = 0;
    	for (char letra : jugador.getAtril()) {
    		puntos += valor(letra);
    	}
    	
    	return puntos;
    }
    
    // Valores de las fichas, igual que los valores utilizados en el tablero
    private int valor(char letter) {
        switch (letter) {
            case 'A': case 'E': case 'I': case 'L': case 'N': case 'O':
            case 'R': case 'S': case 'T': case 'U': return 1;
            
            case 'D': case 'G': return 2;
            
            case 'B': case 'C': case 'M': case 'P': return 3;
            
            case 'F': case 'H': case 'V': case 'Y': return 4;
            
            case 'Q': return 5;
            
            case 'J': case 'X': return 8;
            
            case 'Z': return 10;
            
            default: return 1;
        }
    }
    
    // Devolver el nombre del jugador con mayor puntuacion
    private String calcularGanador() {
    	int puntuacionMax = Integer.MIN_VALUE;
    	
    	Player ganador = null;
    	for (Player jugador : jugadores.values()) {
    		if (jugador.getPuntuacion() > puntuacionMax) {
    			puntuacionMax = jugador.getPuntuacion();
    			ganador = jugador;
    		}
    	}
    	
    	return  ganador != null ? ganador.getNombre() : "Desconocido";
    }
    
    public synchronized String obtenerEstado() {
    	StringBuilder estado = new StringBuilder();
    	
    	// Serializar tablero
    	for (int fila = 0; fila < Tablero.SIZE; fila++) {
    		if (fila > 0) {
    			estado.append("/");
    		}
    		for (int col = 0; col < Tablero.SIZE; col++) {
    			Ficha ficha = tablero.getFicha(fila, col);
    			
    			if (ficha == null) {
    				estado.append(".");
    			} else { 
    				estado.append(ficha.getLetra());   			
    			}
    		}
    	}
    	
    	// Añadir puntuaciones
    	estado.append("|");
    	boolean primero = true;
    	
    	for (Player jugador : jugadores.values()) {
    		if (!primero) {
    			estado.append(",");
    		}
    		
    		estado.append(jugador.getNombre()).append(":").append(jugador.getPuntuacion()).append(" ");
    	}
    	
    	return "STATE|" + estado;
    }
    
    public synchronized Player getJugador(String nombre) {
        return jugadores.get(nombre);
    }
    
    public synchronized String getGanador() {
        return ganador;
    }
    
    public static class Procesamiento {
    	private final ResultadoMov resultado;
        private final String estado;
        private final String atril;
        private final int fichasRobadas;
        private final boolean partidaTerminada;
        private final String ganador;
    	
    	public Procesamiento(ResultadoMov resultado, String estado,
    			String atril, int fichasRobadas, boolean partidaTerminada, String ganador) {
    		this.resultado = resultado;
            this.estado = estado;
            this.atril = atril;
            this.fichasRobadas = fichasRobadas;
            this.partidaTerminada = partidaTerminada;
            this.ganador = ganador;
        }
    	
    	public ResultadoMov getResultado() {
    		return resultado;
    	}
    	
    	public String getEstado() {
    		return estado;
    	}
    	
    	public String getAtril() {
            return atril;
        }

        public int getFichasRobadas() {
            return fichasRobadas;
        }

        public boolean isPartidaTerminada() {
            return partidaTerminada;
        }

        public String getGanador() {
            return ganador;
        }
    }
      
}
