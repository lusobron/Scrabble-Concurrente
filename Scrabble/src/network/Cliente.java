package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

public class Cliente {
	
	public static void main(String[] args) {
		String host = args.length >= 1 ? args[0] : "localhost";
		String nombre = args.length >= 2 ? args[1] : "Jugador"; 
	
		try (Socket socket = new Socket(host, Server.PORT);
			 BufferedReader in = new BufferedReader(
					 new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
			 PrintStream out = new PrintStream(socket.getOutputStream(), true, StandardCharsets.UTF_8 );
			 Scanner teclado = new Scanner(System.in)){
			
			System.out.println("Conectado al servidor.");
			
			// LOGIN y mandar nombre
			out.println(Protocolo.LOGIN + "|" + nombre);
			String respuesta = in.readLine();
			
			System.out.println("Has entrado como " + nombre);
	        System.out.println("Escribe mensajes. Usa /salir para desconectar.\n");
	        
	        // Hilo corriendo continuamente, para recibir mensajes
	        Thread receptor = new Thread(() -> {
	        	try {
	        		String mensaje;
	        		while ((mensaje = in.readLine()) != null) {
	        			System.out.println("[Servidor] " + mensaje);
	        			
	        		}
	        	} catch (IOException e) {
	        		System.out.println("Se ha perdido la conexion con el servidor.");
	        	}
	        });
	        receptor.start();
	        
	        // Hilo principal, para enviar mensajes
	        while (teclado.hasNextLine()) {
	        	String txt = teclado.nextLine();
	        	if (txt.equals("/salir")) {
	        		out.println(Protocolo.QUIT);
	        		break;
	        	}
	        	
	        	out.println(Protocolo.SAY + "|" + txt);
	        }
	        
	        socket.shutdownOutput();
	        System.out.println("Desconectado del servidor.");
		
		} catch (IOException e) {
			System.out.println("No se pudo conectar al servidor: " + e.getMessage());
		}
	}
	
}
