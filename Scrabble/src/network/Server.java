package network;

import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class Server {

	 public static final int PORT = 6666;
	 
	 private final ConcurrentHashMap<String, AtenderPeticion> clientes = new ConcurrentHashMap<>();
	 
	 private final ExecutorService pool = Executors.newCachedThreadPool();
	 
	 public static void main(String[] args) {
	        new Server().start();
	    }
	 
	 public void start() {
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
	 
	 public boolean registrar(String nombre, AtenderPeticion ap) {
		 return clientes.putIfAbsent(nombre, ap) == null;
	 }
	 
	 public void eliminar(String nombre, AtenderPeticion ap) {
		 if (nombre != null) {
			 clientes.remove(nombre, ap);
		 }
	 }
	 
	 public void transmitir(String mensaje) {
	        for (AtenderPeticion cliente : clientes.values()) {
	            cliente.comunicar(mensaje);
	        }
	    }
}
