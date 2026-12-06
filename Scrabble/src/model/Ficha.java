package model;


/* Ficha colocada en una casilla del tablero. */
public class Ficha {
	
	private final char letra;
	private final String playerDueño;
	
	public Ficha(char letra, String playerDueño) {
		this.letra = letra;
		this.playerDueño = playerDueño;
	}
	
	public char getLetra() {
		return letra;
	}
	
	public String getPlayerDueño() {
		return playerDueño;
	}
	
	@Override
	public String toString() {
		return Character.toString(letra);
	}
	
}
