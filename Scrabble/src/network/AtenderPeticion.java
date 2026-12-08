package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import game.GameManager;
import model.Direccion;
import model.Movimiento;
import model.Player;
import model.ResultadoMov;

public class AtenderPeticion implements Runnable{
	
	private final Socket socket;
	private final Server server;
	private PrintStream out;
	private String nombre;
	private Sala sala;
	private boolean registrado = false;
	
	public AtenderPeticion(Socket socket, Server server) {
		this.socket = socket;
		this.server = server;
	}

	@Override
	public void run() {
		
		try (Socket cliente = socket;
			 BufferedReader in = new BufferedReader(
					 new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {			 
			 out = new PrintStream(socket.getOutputStream(), true, StandardCharsets.UTF_8);
			
			// 1. Recibir LOGIN
			String firstMsg = in.readLine();
			
			if (firstMsg == null || !firstMsg.startsWith("LOGIN")) {
				 comunicar("LOGIN_REJECTED|Debes identificarte primero");
	             return;
			}
			
			String[] datosLogin = firstMsg.split("\\|", -1);
			
			if (datosLogin.length != 3
                    || !datosLogin[0].equals(Protocolo.LOGIN)) {
                comunicar(Protocolo.LOGIN_REJECTED + "|Formato de LOGIN incorrecto");
                return;
            }
			
			nombre = datosLogin[1].trim();

			// 2.  Recibir la capacidad solicitada.
			int capacidad;
			try {
				capacidad = Integer.parseInt(datosLogin[2].trim());
            } catch (NumberFormatException e) {
                comunicar(Protocolo.LOGIN_REJECTED + "|Número de jugadores incorrecto");
                return;
            }
			if (capacidad < 1 || capacidad > 4) {
                comunicar( Protocolo.LOGIN_REJECTED + "|La partida debe tener entre 1 y 4 jugadores");
                return;
            }
			
			// 3. Registrar el nombre en el servidor.
            if (!server.registrar(nombre, this)) {
                comunicar("LOGIN_REJECTED|Ese nombre ya esta ocupado");
                return;
            }
            
            // 4. Buscar una sala o crear una nueva.
            try {
            	 sala = server.getGestorSalas().unirseASala(
                         capacidad,
                         nombre,
                         this);
            	 
            	 Player jugador = sala.getJugador(nombre);
            	 if (jugador == null) {
                     throw new IllegalStateException(
                             "No se pudo recuperar el jugador.");
                 }
            	 registrado = true;
            	
            	 // 5. Confirmar el LOGIN.
            	 comunicar(Protocolo.LOGIN_OK
                         + "|" + nombre
                         + "|" + jugador.mostrarAtril()
                         + "|" + sala.getId());

                 System.out.println(nombre + " ha entrado en " + sala.getId());

                 // 6. Notificar el estado de la sala.
                 sala.transmitir(Protocolo.JOIN + "|" + nombre);

                 sala.notificarEstadoSala();
            	 
            } catch (IllegalArgumentException
                    | IllegalStateException e) {

                server.eliminar(nombre, this);
                comunicar(Protocolo.LOGIN_REJECTED + "|" + e.getMessage());
                return;
            }
            
            // 7. Escuchar mensajes del cliente
            String mensaje;
            
            while ((mensaje = in.readLine()) != null) {
            	if (mensaje.equals(Protocolo.QUIT)) {
            		break;
            	}
            	
            	if (mensaje.startsWith(Protocolo.SAY + "|")) {
            		String txt = mensaje.substring((Protocolo.SAY + "|").length()).trim();
            		
            		if (!txt.isEmpty()) {
            			sala.transmitir(Protocolo.CHAT + "|" + nombre + "|" + txt.replace("|", "/"));
            		}
            		
            	}else if (mensaje.startsWith(Protocolo.MOVE + "|")) {
            		procesarMovimiento(mensaje);
            	}
            }
            
		} catch (IOException e) {
			System.out.println("Error de conexión con " + nombre);
			e.printStackTrace();
			
		} finally {
			if (registrado && sala != null) {
				
				// Liberar el nombre global.
		        server.eliminar(nombre, this);
		        
		        Sala salaLocal = sala;
		        
		        // El gestor elimina al jugador de la sala.
                server.getGestorSalas().eliminarJugador(salaLocal, nombre);

                System.out.println( nombre + " se ha desconectado de " + salaLocal.getId());

                // Informar a los jugadores que continúan conectados.
                salaLocal.transmitir(Protocolo.LEAVE + "|" + nombre);

                salaLocal.transmitir(salaLocal.getPartida().obtenerEstado());

		    }
		}
		
	}
	
	// Procesa un movimiento enviado por el cliente.
	private void procesarMovimiento(String mensaje) {
		String[] partes = mensaje.split("\\|", -1);
		
		if (partes.length != 5) {
            comunicar(Protocolo.MOVE_RESULT + "|false|Formato de movimiento incorrecto|0");
            return;
        }

		try {
			
			String palabra = partes[1].trim();
			// Cliente usa coordenads de 1 a 15. El modelo de 0 a 14 
			int fila = Integer.parseInt(partes[2]) - 1;
			int col = Integer.parseInt(partes[3]) - 1;
			Direccion direccion = Direccion.valueOf(partes[4].toUpperCase());
			
			Movimiento mov = new Movimiento(palabra, fila, col, direccion);
			
			synchronized(sala) {
				
				// GameManager valida y procesa el movimiento
				GameManager.Procesamiento procesamiento =
						sala.procesarMovimiento(nombre, mov);
				
				ResultadoMov resultado = procesamiento.getResultado();
				String txtResultado = resultado.getMensaje().replace("|", "/");
				
				// 1. Responder al jugador que ha realizado el movimiento
				comunicar(Protocolo.MOVE_RESULT
						+ "|" + resultado.esAceptado()
						+ "|" + txtResultado
						+ "|" + resultado.getPuntos());
				
				// Si no se acepta el movimiento, no actualizamos el estado
				if (!resultado.esAceptado()) {
					return;
				}
				
				// 2. Actualizar el atril del jugador activo
				comunicar(Protocolo.RACK +"|" 
						+ procesamiento.getAtril() + "|" 
						+ procesamiento.getFichasRobadas());
				
				// 3. Enviar el tablero y las puntuaciones a los jugadores de esta sala.
	            sala.transmitir(procesamiento.getEstado());
	            
	            // 4. Si la partida ha terminado, comunicar el final
	            if (procesamiento.isPartidaTerminada()) {
	                sala.transmitir(Protocolo.GAME_OVER + "|" + procesamiento.getGanador());
	            }
			}

		} catch (IllegalArgumentException e) {
            comunicar(Protocolo.MOVE_RESULT 
            		+ "|false|Movimiento con datos incorrectos|0");
        }
	}
	
	// Envía el mensaje unicamente al jugador asociado a este hilo
	public synchronized void comunicar(String message) {
        if (out != null) {
            out.println(message);
        }
    }
}
