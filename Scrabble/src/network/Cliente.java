package network;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.Scanner;

import model.Tablero;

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
			
			if (respuesta == null ||
                respuesta.startsWith(Protocolo.LOGIN_REJECTED)) {

                System.out.println("No se pudo entrar: " + respuesta);
                return;
            }

            if (!respuesta.startsWith(Protocolo.LOGIN_OK + "|")) {
                System.out.println("Respuesta inesperada del servidor.");
                return;
            }
			System.out.println(respuesta);
            String[] datosLogin = respuesta.split("\\|", -1);
			System.out.println("Has entrado como " + datosLogin[1]);
			
			String[] atrilActual =  {datosLogin.length >= 3 ? datosLogin[2] : "[]"};
			String[] ultimoEstado = { null };
			
			System.out.println("\nComandos:");
            System.out.println("/poner PALABRA FILA COLUMNA H/V");
            System.out.println("/salir");
            System.out.println("Cualquier otro texto se envía al chat.\n");
            
	        // Hilo corriendo continuamente, para recibir mensajes
	        Thread receptor = new Thread(() -> {
	        	try {
	        		String mensaje;
	        		while ((mensaje = in.readLine()) != null) {
	        			if (mensaje.startsWith(Protocolo.STATE + "|")) {
	        				// Guardar estado mas reciente
	        				ultimoEstado[0] = mensaje;
	        				
	        				// Reimprimir toda la pantalla
	        		        mostrarEstado(ultimoEstado[0], atrilActual[0]);
	        			} else if (mensaje.startsWith(Protocolo.RACK + "|")) {
	        				
	        				String[] partes = mensaje.split("\\|", -1);
	                        if (partes.length >= 2) {

	                            // Actualizamos el atril.
	                            atrilActual[0] = partes[1];

	                            // Si ya tenemos un tablero, lo redibujamos.
	                            if (ultimoEstado[0] != null) {
	                                mostrarEstado(ultimoEstado[0], atrilActual[0]);
	                            }
	                        }
	        				
	        			} else if (mensaje.startsWith(Protocolo.GAME_OVER + "|")) {
	        				String[] datos = mensaje.split("\\|", 2);
	        				String ganador = datos[1];
	        				System.out.println("\n***** FIN DEL JUEGO *****");
	        				System.out.println("Ganador: " + ganador);
	        				
	        			} else {
	        		            System.out.println("[Servidor] " + mensaje);
	        		    }
	        			
	        		}
	        	} catch (IOException e) {
	        		System.out.println("Se ha perdido la conexion con el servidor.");
	        	}
	        });
	        receptor.start();
	        
	        // Hilo principal, para enviar mensajes
	        while (teclado.hasNextLine()) {
	        	String txt = teclado.nextLine();
	        	if (txt.toLowerCase().equals("/salir")) {
	        		out.println(Protocolo.QUIT);
	        		break;
	        	}
	        	
	        	if(txt.toLowerCase().startsWith("/poner")) {
	        		String[] partes = txt.split("\\s+");
	        		
	        		String direccion;
	        		if (partes[4].equalsIgnoreCase("H")) {
                        direccion = "HORIZONTAL";

                    } else if (partes[4].equalsIgnoreCase("V")) {
                        direccion = "VERTICAL";

                    } else {
                        System.out.println("La dirección debe ser H o V.");
                        continue;
                    }
	        		
	        		 out.println(Protocolo.MOVE
	                            + "|" + partes[1]
	                            + "|" + partes[2]
	                            + "|" + partes[3]
	                            + "|" + direccion);
	        	} else if (!txt.isEmpty()) {

                    out.println(Protocolo.SAY + "|" + txt);
                }
	        }
	        
	        socket.shutdownOutput();
	        System.out.println("Desconectado del servidor.");
		
		} catch (IOException e) {
			System.out.println("No se pudo conectar al servidor: " + e.getMessage());
		}
	}
	
	private static void mostrarEstado(String mensaje, String atril) throws IOException {

	    // Quitar el prefijo STATE|
	    String contenido = mensaje.substring(
	            (Protocolo.STATE + "|").length());

	    // Separar tablero y puntuaciones
	    String[] partes = contenido.split("\\|", 2);

	    if (partes.length < 2) {
	        System.out.println("Estado del tablero incorrecto.");
	        return;
	    }

	    Tablero tablero = Tablero.desdeEstado(partes[0]);
	    
	    // Limpiar la consola y colocar cursor al principio.

		 for(int i = 0; i < 100; i++)
		 {
		     System.out.println("");
		 }


        // ATRIL
        System.out.println("ATRIL:");
        System.out.println(atril);
        
        // TABLERO
	    System.out.println("\n==================== TABLERO ====================");
	    System.out.println(tablero);
	    System.out.println("=================================================");
	    
	    // PUNTUACIONES
	    System.out.println("\nPUNTUACIONES: ");
	    
	    String[] puntuaciones = partes[1].split(",");
	    for (String puntuacion : puntuaciones) {
	    	System.out.println(" " + puntuacion);
	    }
	    
	    System.out.println("\n=================================================");
	}
	
}
