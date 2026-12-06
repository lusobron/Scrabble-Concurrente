package validation;


import java.io.BufferedReader;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/* Diccionario local cargado una vez en memoria. */
public class WordValidator {

	private final Set<String> palabras = new HashSet<>();
	
	public WordValidator(Path rutaDiccionario) throws IOException {
		try (BufferedReader in = Files.newBufferedReader(rutaDiccionario, StandardCharsets.UTF_8)) {
			String linea;
			while ((linea = in.readLine()) != null) {
				String normalizada = normalizar(linea);
				if (!normalizada.isEmpty() && !normalizada.startsWith("#")) {
					palabras.add(normalizada);
				}
			}
		}
		if (palabras.isEmpty()) {
            throw new IOException("El diccionario está vacío: " + rutaDiccionario);
		}
	}
	
	public boolean esPalabraValida(String palabra) {
		return palabra != null && palabras.contains(normalizar(palabra));  
	}
	
	public int size() {
		return palabras.size();
	}
	
	public static String normalizar(String palabra) {
        return Normalizer.normalize(palabra.trim(), Normalizer.Form.NFC)
                .toUpperCase(Locale.ROOT);
    }
	
}
