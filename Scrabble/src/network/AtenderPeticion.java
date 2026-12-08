package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

import game.GameManager;
import model.*;

public class AtenderPeticion implements Runnable{
	
	private final Socket socket;
	private final Server server;
	private PrintStream out;
	private String nombre;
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
			
			String firstMsg = in.readLine();
			
			// Primer mensaje tiene que ser LOGIN
			if (firstMsg == null || !firstMsg.startsWith("LOGIN")) {
				 comunicar("LOGIN_REJECTED|Debes identificarte primero");
	             return;
			}
			
			// 1. Recibir LOGIN
			nombre = firstMsg.substring("LOGIN|".length()).trim();

			// 2. Registrar nombre en el servidor
            if (!server.registrar(nombre, this)) {
                comunicar("LOGIN_REJECTED|Ese nombre ya esta ocupado");
                return;
            }
            
            // 3. Registrar al jugador en la partida
            Player jugador = server.getPartida().registrarJugador(nombre);
            registrado = true;
            
            // Mostrarle su atril
            comunicar(Protocolo.LOGIN_OK + "|" + nombre + "|" + jugador.mostrarAtril());
            System.out.println(nombre + " se ha conectado");
            
            server.transmitir(Protocolo.JOIN + "|" + nombre);            
            server.transmitir(server.getPartida().obtenerEstado());
            
            // 4. Escuchar mensajes del cliente
            String mensaje;
            
            while ((mensaje = in.readLine()) != null) {
            	if (mensaje.equals(Protocolo.QUIT)) {
            		break;
            	}
            	
            	if (mensaje.startsWith(Protocolo.SAY + "|")) {
            		String txt = mensaje.substring((Protocolo.SAY + "|").length()).trim();
            		
            		if (!txt.isEmpty()) {
            			server.transmitir(Protocolo.CHAT + "|" + nombre + "|" + txt);
            		}
            		
            	}else if (mensaje.startsWith(Protocolo.MOVE + "|")) {
            		procesarMovimiento(mensaje);
            	}
            }
            
		} catch (IOException e) {
			System.out.println("Error de conexión con " + nombre);
			e.printStackTrace();
			
		} finally {
			if (registrado) {
		        server.eliminar(nombre, this);
		        server.getPartida().eliminarJugador(nombre);  
		        System.out.println(nombre + " se ha desconectado");
		        
		        server.transmitir(Protocolo.LEAVE + "|" + nombre);
		        server.transmitir(server.getPartida().obtenerEstado());
		    }
		}
		
	}
	
	private void procesarMovimiento(String mensaje) {
		String[] partes = mensaje.split("\\|", -1);
		
		try {
			String palabra = partes[1].trim();
			int fila = Integer.parseInt(partes[2]);
			int col = Integer.parseInt(partes[3]);
			Direccion direccion = Direccion.valueOf(partes[4].toUpperCase());
			
			Movimiento mov = new Movimiento(palabra, fila, col, direccion);
			
			// GameManager valida y procesa el movimiento
			GameManager.Procesamiento procesamiento =
					server.getPartida().procesarMovimiento(nombre, mov);
			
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
			
			// 3. Enviar el tablero y las puntuaciones a todos.
            server.transmitir(procesamiento.getEstado());

            // 4. Si la partida ha terminado, comunicar a todos
            if (procesamiento.isPartidaTerminada()) {
                server.transmitir(Protocolo.GAME_OVER 
                		+ "|" + procesamiento.getGanador());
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
