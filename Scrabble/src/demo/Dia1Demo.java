package demo;

import java.nio.file.Path;

import model.Tablero;
import model.Direccion;
import model.Movimiento;
import model.ResultadoMov;
import model.Player;
import validation.WordValidator;

/* Prueba manual de la lógica, sin sockets ni interfaz gráfica. */
public final class Dia1Demo {
    private Dia1Demo() { }

    public static void main(String[] args) throws Exception {
        Path rutaDiccionario = Path.of("resources", "diccionario-demo.txt");
        WordValidator validator = new WordValidator(rutaDiccionario);

        Tablero board = new Tablero();
        Player irati = new Player("Irati", "CASA");

        System.out.println("Palabras cargadas: " + validator.size());

        // Primera palabra: debe cubrir el centro (7,7).
        ResultadoMov primero = board.realizarMovimiento(
                new Movimiento("CASA", 7, 5, Direccion.HORIZONTAL), irati, validator);
        System.out.println("Jugada 1: " + primero);

        // Segunda palabra: cruza la A de CASA en (7,6).
        Player luis = new Player("Luis", "AS");
        ResultadoMov segundo = board.realizarMovimiento(
                new Movimiento("ASA", 7, 6, Direccion.VERTICAL), luis, validator);
        System.out.println("Jugada 2 (cruce): " + segundo);

        // Tercera palabra: Añade S a la palabra CASA
        Player juan = new Player("Juan", "ERASS");
        ResultadoMov tercero = board.realizarMovimiento(
                new Movimiento("CASAS", 7, 5, Direccion.HORIZONTAL), juan, validator);
        System.out.println("Jugada 3 (alargue): " + tercero);

        
        // Esta palabra no está en el diccionario y debe rechazarse sin alterar el tablero.
        Player carlos = new Player("Juan", "HRGODAOT");
        ResultadoMov invalido = board.realizarMovimiento(
                new Movimiento("GOT", 8, 10, Direccion.HORIZONTAL), carlos, validator);
        System.out.println("Jugada 4 (inválida): " + invalido);
        
       
        System.out.println("\nAtril de Irati: " + irati.mostrarAtril());
        System.out.println("Atril de Luis: " + luis.mostrarAtril());
        System.out.println("Atril de Juan: " + juan.mostrarAtril());
        System.out.println("Atril de Carlos: " + carlos.mostrarAtril());
        System.out.println("Puntuación de Irati: " + irati.getPuntuacion());
        System.out.println("Puntuación de Luis: " + luis.getPuntuacion());
        System.out.println("Puntuación de Juan: " + juan.getPuntuacion());
        System.out.println("Puntuación de Carlos: " + carlos.getPuntuacion());

        
        System.out.println("\nTablero final:");
        System.out.println(board);
    }
}
