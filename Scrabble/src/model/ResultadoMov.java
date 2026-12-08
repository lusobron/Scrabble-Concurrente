package model;

/* Resultado de intentar aplicar un movimiento. */
public class ResultadoMov {
	
	private final boolean aceptado;
	private final String mensaje;
	private final int puntos;
	
	private ResultadoMov(boolean aceptado, String mensaje, int puntos) {
		this.aceptado = aceptado;
		this.mensaje = mensaje;
		this.puntos = puntos;
	}
	
	public static ResultadoMov aceptado(int puntos) {
		return new ResultadoMov(true, "Movimiento aceptado.", puntos);
	}
	
	public static ResultadoMov rechazado(String mensaje) {
		return new ResultadoMov(false, mensaje, 0);
	}
	
	public boolean esAceptado() {
		return aceptado;
	}
	
	public String getMensaje() {
		return mensaje;
	}
	
	public int getPuntos() {
		return puntos;
	}
	
	@Override
	public String toString() {
		return (aceptado ? "ACEPTADO" : "RECHAZADO") + ": " + mensaje
				+ (aceptado ? " Puntos: " + puntos : "");
	}
	
}
