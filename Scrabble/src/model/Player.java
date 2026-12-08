package model;

import java.util.List;
import java.util.ArrayList;

/* Modelo mínimo de jugador. Las fichas se asignan 
 * explícitamente en esta primera fase. */
public class Player {
	
	private final String nombre;
	private final List<Character> atril = new ArrayList<>();
	private int puntuacion;
	
	public Player(String nombre, String atrilInicial) {
		if (nombre == null || nombre.isBlank()) {
            throw new IllegalArgumentException("El jugador necesita un nombre.");
		}
		this.nombre = nombre;
		if (atrilInicial != null) {
			for (char c : atrilInicial.toUpperCase().toCharArray()) {
				if (Character.isLetter(c)) {
					atril.add(c);
				}
			}
		}
	}
	
	public String getNombre() {
		return nombre;
	}
	
	public List<Character> getAtril() {
		return atril;
	}
	
	public String mostrarAtril() {
		return atril.toString();
	}
	
	public int getPuntuacion() {
		return puntuacion;
	}
	
	public boolean tieneLetras(List<Character> letrasNecesarias) {
		List<Character> letrasDisponibles = new ArrayList<>(atril);
			for (char letra : letrasNecesarias) {
				if (!letrasDisponibles.remove(Character.valueOf(letra))) {
					return false;
				}
			}
		return true;
	}
	
	/* Se invoca únicamente después de validar completamente el movimiento. */
	public void consumeLetras (List<Character> letrasUsadas) {
		if (!tieneLetras(letrasUsadas)) {
			 throw new IllegalStateException("El atril ya no contiene las letras necesarias.");
		}
		for (char letra : letrasUsadas) {
			atril.remove(Character.valueOf(letra));
		}
	}
	
	public void addPuntuacion(int puntos) {
		if (puntos < 0) {
            throw new IllegalArgumentException("La puntuación no puede ser negativa.");	
		}
		puntuacion += puntos;
	}
	
	public void restarPuntuacion(int puntos) {
	    if (puntos < 0) {
	        throw new IllegalArgumentException(
	                "Los puntos a restar no pueden ser negativos.");
	    }

	    puntuacion -= puntos;
	}

	public int getNumeroFichas() {
	    return atril.size();
	}

	public boolean tieneAtrilVacio() {
	    return atril.isEmpty();
	}

	public void anadirFicha(char letra) {
	    if (Character.isLetter(letra)) {
	        atril.add(Character.toUpperCase(letra));
	    }
	}
}
