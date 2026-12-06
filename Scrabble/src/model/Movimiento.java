package model;


/* Movimiento solicitado por un jugador. Fila y columna empiezan en cero. */
public class Movimiento {
	
	private final String palabra;
	private final int row;
	private final int col;
	private final Direccion direccion;
	
	public Movimiento(String palabra, int row, int col, Direccion direccion) {
		if (palabra == null || direccion == null) {
			throw new IllegalArgumentException("La palabra y la dirección son obligatorias.");
		}
		this.palabra = palabra;
		this.row = row;
		this.col = col;
		this.direccion = direccion;
	}
	
	public String getPalabra()	{
		return palabra;
	}
	
	public int getRow() {
		return row;
	}
	
	public int getCol() {
		return col;
	}
	
	public Direccion getDireccion() {
		return direccion;
	}
	
}
