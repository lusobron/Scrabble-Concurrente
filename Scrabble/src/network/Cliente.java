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
		
		 try (Scanner teclado = new Scanner(System.in)) {
	            // 1. Nombre del jugador.
	            String nombre;

	            if (args.length >= 2) {
	                nombre = args[1];
	            } else {
	                System.out.print("Introduce tu nombre: ");
	                nombre = teclado.nextLine().trim();
	            }

	            // 2. Elegir capacidad de la partida.
	            int capacidad = 0;

	            while (capacidad < 1 || capacidad > 4) {
	                System.out.print("¿Cuántos jugadores tendrá la partida? (1-4): ");

	                String entrada = teclado.nextLine().trim();
	                try {
	                    capacidad = Integer.parseInt(entrada);
	                } catch (NumberFormatException e) {
	                    capacidad = 0;
	                }
	                
	                if (capacidad < 1 || capacidad > 4) {
	                    System.out.println("Introduce un número entre 1 y 4.");
	                }
	            }
	            
	            // 3. Conectar con el servidor
	
	            try (Socket socket = new Socket(host, Server.PORT);
					 BufferedReader in = new BufferedReader(
							 new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
					 PrintStream out = new PrintStream(socket.getOutputStream(), true, StandardCharsets.UTF_8 )) 
	            {
					System.out.println("Conectado al servidor.");
					
					// 4. Enviar LOGIN con el nombre y la capacidad.
					out.println(Protocolo.LOGIN + "|" + nombre + "|" + capacidad);
					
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
		            
		            String[] datosLogin = respuesta.split("\\|", -1);

		            String atrilInicial = datosLogin[2];
	                String idSala = datosLogin.length >= 4 ? datosLogin[3] : "Desconocida";

	                System.out.println("Has entrado como " + nombre);
	                System.out.println("Sala asignada: " + idSala);
	                
	                // Variables compartidas entre ambos hilos.
	                final String[] atrilActual = {atrilInicial};
	                final String[] ultimoEstado = {null};
	                
					System.out.println("\nComandos:");
		            System.out.println("/poner PALABRA FILA COLUMNA H/V");
		            System.out.println("/salir");
		            System.out.println("Cualquier otro texto se envía al chat.\n");
		            
			        // 5. Hilo receptor, para recibir mensajes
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
		
			        				// Actualizar el atril
			        			    if (partes.length >= 2) {
			        			        atrilActual[0] = partes[1];
			        			    }
			        				
			        			}else if (mensaje.startsWith(Protocolo.WAITING + "|")) {
	                                String[] partes = mensaje.split("\\|", -1);

	                                if (partes.length >= 3) {
	                                    System.out.println("\nEsperando jugadores... "
	                                            + partes[1] + "/" + partes[2]);
	                                }
 
			        			} else if (mensaje.equals(Protocolo.GAME_START)) {
	                                System.out.println("\n¡La partida ha comenzado!");

	                            } else if (mensaje.startsWith(Protocolo.GAME_OVER + "|")) {
			        				String[] partes = mensaje.split("\\|", 2);
			        				String ganador = partes[1];
			        				
			        				System.out.println("\n***** FIN DEL JUEGO *****");
			        				System.out.println("Ganador: " + ganador);
			        				System.out.println("***************************");
			        				
			        			} else if (mensaje.startsWith(Protocolo.MOVE_RESULT + "|")) {
	                                String[] partes = mensaje.split("\\|", 4);

	                                if (partes.length >= 3) {
	                                	System.out.println("\n" + partes[2]);
	                                }

	                            } else if (mensaje.startsWith(Protocolo.CHAT + "|")) {

	                                String[] partes = mensaje.split("\\|", 3);

	                                if (partes.length == 3) {
	                                    System.out.println("\n[" + partes[1]+ "]: " + partes[2]);
	                                }

	                            } else if (mensaje.startsWith(Protocolo.JOIN + "|")) {
	                            	System.out.println("\nSe ha unido "
	                                        + mensaje.substring((Protocolo.JOIN + "|").length()));

	                            } else if (mensaje.startsWith(Protocolo.LEAVE + "|")) {
	                                System.out.println("\nSe ha desconectado "
	                                        + mensaje.substring((Protocolo.LEAVE + "|").length()));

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
			        	String txt = teclado.nextLine().trim();
			        	
			        	if (txt.toLowerCase().equals("/salir")) {
			        		out.println(Protocolo.QUIT);
			        		break;
			        	}
			        	
			        	if(txt.toLowerCase().startsWith("/poner")) {
			        		
			        		// Expresion regular para quitar todo tipo de espacios en blanco y tabulaciones
			        		String[] partes = txt.split("\\s+");
			        		
			        		if (partes.length != 5) {
	                            System.out.println("Formato: /poner PALABRA FILA COLUMNA H/V");
	                            continue;
	                        }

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
			        
	            }
		} catch (IOException e) {
			System.out.println("No se pudo conectar al servidor: " + e.getMessage());
		}
	}
	
	// Mostrar el último estado recibido del tablero
	private static void mostrarEstado(String mensaje, String atril) throws IOException {

	    // Quitar el prefijo STATE|.
	    String contenido = mensaje.substring((Protocolo.STATE + "|").length());

	    // Separar tablero y puntuaciones.
	    String[] partes = contenido.split("\\|", 2);

	    if (partes.length < 2) {
	        System.out.println("Estado del tablero incorrecto.");
	        return;
	    }

	    Tablero tablero = Tablero.desdeEstado(partes[0]);
	    
	    // Limpiar la consola.
		 for(int i = 0; i < 50; i++)
		 {
		     System.out.println("");
		 }
        
        // TABLERO
	    System.out.println("\n========================= TABLERO =========================");
	    System.out.println(tablero);	    

        // ATRIL
        System.out.println("ATRIL:");
        System.out.println(atril);
        
	    // PUNTUACIONES
	    System.out.println("\nPUNTUACIONES: ");
	    
	    String[] puntuaciones = partes[1].split(",");
	    for (String puntuacion : puntuaciones) {
	    	System.out.println(" " + puntuacion);
	    }	   
	}
	
}
