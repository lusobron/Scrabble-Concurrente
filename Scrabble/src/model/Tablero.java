package model;

import java.util.List;
import java.util.ArrayList;

import validation.WordValidator;

/*
 * Tablero 15x15 y reglas básicas de colocación.
 * Esta clase todavía no incorpora sincronización: en la fase de red, el servidor
 * deberá proteger la validación + aplicación como una única operación crítica.
 */
public class Tablero {

	public static final int SIZE = 15;
	public final Ficha[][] casillas = new Ficha[SIZE][SIZE];
	
	// Construir tablero desde estado
	public static Tablero desdeEstado(String estado) {

	    Tablero tablero = new Tablero();

	    String[] filas = estado.split("/");

	    if (filas.length != SIZE) {
	        throw new IllegalArgumentException("Número de filas incorrecto");
	    }

	    for (int fila = 0; fila < SIZE; fila++) {

	        if (filas[fila].length() != SIZE) {
	            throw new IllegalArgumentException("Tamaño de fila incorrecto");
	        }

	        for (int columna = 0; columna < SIZE; columna++) {

	            char letra = filas[fila].charAt(columna);

	            if (letra != '.') {
	                tablero.casillas[fila][columna] =
	                        new Ficha(letra, "Desconocido");
	            }
	        }
	    }

	    return tablero;
	}
	
	
	//  Devuelve la ficha situada en una posición del tablero. */
	public Ficha getFicha(int row, int col) {
		if (!enLimites(row, col)) {
            throw new IndexOutOfBoundsException("Coordenadas fuera del tablero.");
        }
		return casillas[row][col];
	}
	
	//	Comprueba y realiza un movimiento de un jugador.
	//	Valida la palabra, las fichas disponibles, la posición y las palabras formadas.
	//	Si el movimiento es válido, actualiza el tablero y la puntuación del jugador.
	public ResultadoMov realizarMovimiento(Movimiento mov, Player player, WordValidator validator) {
		
		// Comprobar que el movimiento, el jugador y el diccionario existen.
		if (mov == null || player == null || validator == null) {
			return ResultadoMov.rechazado("Movimiento, jugdor o diccionario no disponible.");
		}
		
		// Obtener la palabra y eliminar espacios y diferencias de formato.
		String palabra = WordValidator.normalizar(mov.getPalabra());
		if (palabra.isEmpty()) {
			return ResultadoMov.rechazado("La palabra está vacía.");
		}
		
		
		// Calcular las coordenadas finales de la palabra según su dirección.
		int dr = mov.getDireccion() == Direccion.VERTICAL ? 1 : 0;
		int dc = mov.getDireccion() == Direccion.HORIZONTAL ? 1 : 0;
		int endRow = mov.getRow() + dr * (palabra.length() - 1);
		int endCol = mov.getCol() + dc * (palabra.length() - 1);
		if (!enLimites(mov.getRow(), mov.getCol()) || !enLimites(endRow, endCol)) {
			return ResultadoMov.rechazado("La palabra se sale de los límites del tablero.");
		}
		
		// Crear una copia del tablero para realizar las comprobaciones sin modificar el original.
		Ficha[][] candidata = copiarTablero();
		List<Character> letrasAConsumir = new ArrayList<>();
		boolean hayOverlap = false;
		boolean hayToques = false;
		
		// Comprobar las fichas existentes y colocar las nuevas en el tablero provisional.
		for (int i = 0; i < palabra.length(); i++) {
			// Si es horizontal, mantiene siempre la misma fila
			int row = mov.getRow() + dr * i;
			// Si es vertical, mantiene siempre la misma columna
			int col = mov.getCol() + dc * i;
			char letra = palabra.charAt(i);
			Ficha actual = casillas[row][col];
			
			// Si la casilla está ocupada, comprueba que coincida la letra, sino, coloca una nueva ficha
			if (actual != null) {
				if (actual.getLetra() != letra) {
					return ResultadoMov.rechazado("La letra no coincide con la ficha colocada");
				}
				hayOverlap = true;
			} else {
				candidata[row][col] = new Ficha(letra, player.getNombre());
				letrasAConsumir.add(letra);
			}
		}
		
		// Comprobar que se añade alguna ficha nueva y que el jugador dispone de las letras necesarias.
		if (letrasAConsumir.isEmpty()) {
            return ResultadoMov.rechazado("El movimiento no añade ninguna ficha nueva.");
        }
        if (!player.tieneLetras(letrasAConsumir)) {
            return ResultadoMov.rechazado("El atril no contiene las letras necesarias.");
        }
        
        // Reconstruir la palabra completa con las fichas existentes.
        String palabraCompleta = obtenerPalabra(candidata, mov.getRow(), mov.getCol(), dr, dc);
        // Validar la palabra resultante.
        if (!validator.esPalabraValida(palabraCompleta)) {
            return ResultadoMov.rechazado(
            		"La palabra no está en el diccionario: " + palabraCompleta);
        }

        // Comprobar que la primera palabra pasa por el centro.
        if (tableroVacio()) {
        	if (!cubreCentro(mov, palabra.length())) {
        		return ResultadoMov.rechazado("La primera palabra debe cubrir la casilla central (7,7).");
        	}
        } else {
        	// En los siguientes turnos, comprobar que la palabra se conecta con alguna ya existente.
        	if (hayOverlap) {
        		hayToques = true;
        	}
        	for (int i = 0; i < palabra.length() && !hayToques; i++) {
        		int row = mov.getRow() + dr * i;
        		int col = mov.getCol() + dc * i;
        		if (casillas[row][col] == null && tieneVecino(row, col)) {
        			hayToques = true;
        		}
        	}
        	if (!hayToques) {
        		return ResultadoMov.rechazado("La palabra debe conectar con alguna ficha del tablero.");	
        	}
        }
        
        
        int crossDr = mov.getDireccion() == Direccion.HORIZONTAL ? 1 : 0;
        int crossDc = mov.getDireccion() == Direccion.VERTICAL ? 1 : 0;
        int puntos = valorPalabra(palabraCompleta);
        
        // Comprobar las palabras formadas perpendicularmente y sumar los puntos de la jugada.
        for (int i = 0; i < palabra.length(); i++) {
        	int row = mov.getRow() + crossDr * i;
        	int col = mov.getCol() + crossDc * i;
        	
        	// Solo comprobar las fichas nuevas.
        	if (casillas[row][col] == null) {
        		String palabraCruzada = obtenerPalabra(candidata, row, col, crossDr, crossDc);
        		if (palabraCruzada.length() > 1) {
        			if(!validator.esPalabraValida(palabraCruzada)) {
        				return ResultadoMov.rechazado("El cruce forma una palabra no válida. " + palabraCruzada);
        			}
        			puntos += valorPalabra(palabraCruzada);
        		}
        		
        	}
        }
        
        // Si todas las comprobaciones son correctas, consumir las letras del atril,
        // actualizar el tablero y añadir los puntos al jugador.
        player.consumeLetras(letrasAConsumir);
        for (int r = 0; r < SIZE; r++) {
        	System.arraycopy(candidata[r], 0, casillas[r], 0, SIZE);
        }
        player.addPuntuacion(puntos);
        return ResultadoMov.aceptado(puntos);
	}

	// Devuelve el valor en puntos de una letra según las reglas del Scrabble.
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
	
	// Comprueba si una posición está dentro de los límites del tablero.
	private boolean enLimites(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }
	
	// Crea una copia del tablero para comprobar un movimiento
	// sin modificar el tablero original. 
	private Ficha[][] copiarTablero() {
		Ficha[][] copia = new Ficha[SIZE][SIZE];
        for (int r = 0; r < SIZE; r++) {
            System.arraycopy(casillas[r], 0, copia[r], 0, SIZE);
        }
        return copia;
    }
	
	// Comprueba si el tablero está vacío, es decir, si todavía no hay fichas.
	private boolean tableroVacio() {
        for (Ficha[] row : casillas) {
            for (Ficha tile : row) {
                if (tile != null) return false;
            }
        }
        return true;
    }
	
	// Comprueba si la palabra colocada cubre la casilla central del tablero.
	private boolean cubreCentro(Movimiento mov, int length) {
        for (int i = 0; i < length; i++) {
            int row = mov.getRow() + (mov.getDireccion() == Direccion.VERTICAL ? i : 0);
            int col = mov.getCol() + (mov.getDireccion() == Direccion.HORIZONTAL ? i : 0);
            if (row == SIZE / 2 && col == SIZE / 2) {
                return true;
            }
        }
        return false;
    }
	
	// Comprueba si una casilla tiene alguna ficha en una posición adyacente.
	private boolean tieneVecino(int row, int col) {
        return (enLimites(row - 1, col) && casillas[row - 1][col] != null)
                || (enLimites(row + 1, col) && casillas[row + 1][col] != null)
                || (enLimites(row, col - 1) && casillas[row][col - 1] != null)
                || (enLimites(row, col + 1) && casillas[row][col + 1] != null);
    }
	
	// Reconstruye una palabra del tablero empezando desde una posición
	// y siguiendo la dirección indicada.
	private String obtenerPalabra(Ficha[][] grid, int row, int col, int dr, int dc) {
        int startRow = row;
        int startCol = col;
        while (enLimites(startRow - dr, startCol - dc)
                && grid[startRow - dr][startCol - dc] != null) {
            startRow -= dr;
            startCol -= dc;
        }

        StringBuilder result = new StringBuilder();
        int r = startRow;
        int c = startCol;
        while (enLimites(r, c) && grid[r][c] != null) {
            result.append(grid[r][c].getLetra());
            r += dr;
            c += dc;
        }
        return result.toString();
    }
	
	private int valorPalabra(String palabra) {
	    int puntos = 0;
	    for (int i = 0; i < palabra.length(); i++) {
	        puntos += valor(palabra.charAt(i));
	    }
	    return puntos;
	}
	
	// Devuelve una representación del tablero.
//	@Override
//    public String toString() {
//        StringBuilder out = new StringBuilder("    ");
//        for (int c = 0; c < SIZE; c++) out.append(String.format("%2d ", c));
//        out.append('\n');
//        for (int r = 0; r < SIZE; r++) {
//            out.append(String.format("%2d  ", r));
//            for (int c = 0; c < SIZE; c++) {
//                out.append(casillas[r][c] == null ? " . " : " " + casillas[r][c] + " ");
//            }
//            out.append('\n');
//        }
//        return out.toString();
//    }
	
	@Override
	public String toString() {
	    StringBuilder out = new StringBuilder();

	    // Cabecera con números de columna (cada celda ocupa 4 caracteres: "| X ")
	    out.append("    ");
	    for (int c = 0; c < SIZE; c++) out.append(String.format(" %2d ", c+1));
	    out.append('\n');

	    String separador = lineaSeparadora();

	    out.append(separador);
	    for (int r = 0; r < SIZE; r++) {
	        out.append(String.format("%2d  ", r+1));
	        for (int c = 0; c < SIZE; c++) {
	            out.append("| ")
	               .append(casillas[r][c] == null ? "." : casillas[r][c])
	               .append(' ');
	        }
	        out.append("|\n");
	        out.append(separador);
	    }
	    return out.toString();
	}

	private String lineaSeparadora() {
	    StringBuilder sb = new StringBuilder("    ");
	    for (int c = 0; c < SIZE; c++) sb.append("+---");
	    sb.append("+\n");
	    return sb.toString();
	}
}
