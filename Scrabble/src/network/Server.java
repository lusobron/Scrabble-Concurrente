package network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import game.GameManager;
import validation.WordValidator;

public class Server {

	 public static final int PORT = 6666;	 
	 private final ConcurrentHashMap<String, AtenderPeticion> clientes = new ConcurrentHashMap<>();	 
	 private final ExecutorService pool = Executors.newCachedThreadPool();	 
	 private GestorSalas gestorSalas;
	 
	 public static void main(String[] args) {
	        new Server().start();
	    }
	 
	 public void start() {		 
		 try {
			 Path rutaDiccionario = Path.of("resources", "diccionario.txt");
			 WordValidator validator = new WordValidator(rutaDiccionario);
			// El gestor compartirá el diccionario entre las salas.
	        gestorSalas = new GestorSalas(validator);

	        } catch (IOException e) {
	            System.out.println("No se pudo cargar el diccionario.");
	            e.printStackTrace();
	            return;
	        }
		 
		 System.out.println("Servidor iniciado en el puerto " + PORT);
		 
		 try (ServerSocket server = new ServerSocket(PORT)){
			 while(!pool.isShutdown()) {
				 Socket socket = server.accept();
				 System.out.println("Nueva conexion: " + socket.getRemoteSocketAddress());
				 
				 AtenderPeticion ap = new AtenderPeticion(socket, this);
				 pool.execute(ap);
			 }	 
		 } catch (IOException e) {
			e.printStackTrace();
		} finally {
			pool.shutdown();
		}
	 }
	 
	 public GestorSalas getGestorSalas() {
	        return gestorSalas;
	    }
	 
	 // Registra un nombre de usuario en el servidor
	 public boolean registrar(String nombre, AtenderPeticion ap) {
		 return clientes.putIfAbsent(nombre, ap) == null;
	 }
	 
	 //  Elimina el nombre cuando el cliente se desconecta.
	 public void eliminar(String nombre, AtenderPeticion ap) {
		 if (nombre != null) {
			 clientes.remove(nombre, ap);
		 }
	 }
}
