package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

public class AtenderPeticion implements Runnable{
	
	private final Socket socket;
	private final Server server;
	private PrintStream out;
	private String nombre;
	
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
			
			nombre = firstMsg.substring("LOGIN|".length()).trim();
			
			if (nombre.isEmpty() || nombre.contains("|")) {
                comunicar("LOGIN_REJECTED|Nombre no valido");
                return;
            }

            if (!server.registrar(nombre, this)) {
                comunicar("LOGIN_REJECTED|Ese nombre ya esta ocupado");
                return;
            }
            
            comunicar(Protocolo.LOGIN_OK + "|" + nombre);
            System.out.println(nombre + " se ha conectado");

            server.transmitir(Protocolo.JOIN + "|" + nombre);
            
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
            	}
            }
            
		} catch (IOException e) {
			System.out.println("Error de conexión con " + nombre);
			e.printStackTrace();
			
		} finally {
			server.eliminar(nombre, this);
			
			if(nombre != null) {
				System.out.println(nombre + " se ha desconectado");
				server.transmitir(Protocolo.LEAVE + "|" + nombre);
			}
		}
		
	}
	
	public synchronized void comunicar(String message) {
        if (out != null) {
            out.println(message);
        }
    }
}
