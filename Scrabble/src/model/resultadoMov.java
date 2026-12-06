package model;

/* Resultado de intentar aplicar un movimiento. */
public class resultadoMov {
	
	private final boolean aceptado;
	private final String mensaje;
	private final int puntos;
	
	private resultadoMov(boolean aceptado, String mensaje, int puntos) {
		this.aceptado = aceptado;
		this.mensaje = mensaje;
		this.puntos = puntos;
	}
	
	public static resultadoMov aceptado(int puntos) {
		return new resultadoMov(true, "Movimiento aceptado.", puntos);
	}
	
	public static resultadoMov rechazado(String mensaje) {
		return new resultadoMov(false, mensaje, 0);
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
