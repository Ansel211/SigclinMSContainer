import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Genera k8s/03-postgres-init-sql.yaml: un ConfigMap por base de datos con los mismos scripts
 * que docker-compose.yml monta en /docker-entrypoint-initdb.d (postgres-init/ + db/).
 *
 * Uso, desde la raíz de SigclinMSContainer (Java 21 o superior, sin compilar):
 *   java k8s/tools/GenerarSqlConfigMaps.java
 */
public class GenerarSqlConfigMaps {

    record BaseDeDatos(String nombre, String carpetaInit, String carpetaDb, String prefijo) {}

    static final List<BaseDeDatos> BASES = List.of(
            new BaseDeDatos("auth", "Auth", "01.authDb", "authDb"),
            new BaseDeDatos("medicos", "Medicos", "02.medicosDb", "medicosDb"),
            new BaseDeDatos("pacientes", "Pacientes", "03.pacientesDb", "pacientesDb"),
            new BaseDeDatos("citas", "Citas", "04.citasDb", "citasDb"),
            new BaseDeDatos("clinica", "Clinica", "05.clinicaDb", "clinicaDb"));

    public static void main(String[] args) throws IOException {
        Path raiz = Path.of("").toAbsolutePath();
        if (!Files.isDirectory(raiz.resolve("db")) || !Files.isDirectory(raiz.resolve("postgres-init"))) {
            throw new IllegalStateException("Ejecuta el generador desde la raíz de SigclinMSContainer.");
        }

        StringBuilder yaml = new StringBuilder()
                .append("# GENERADO por k8s/tools/GenerarSqlConfigMaps.java a partir de postgres-init/ y db/.\n")
                .append("# No editar a mano: si cambian esos scripts, vuelve a ejecutar el generador.\n")
                .append("# Son los mismos archivos que docker-compose.yml monta en /docker-entrypoint-initdb.d.\n");

        for (int i = 0; i < BASES.size(); i++) {
            BaseDeDatos bd = BASES.get(i);
            Map<String, Path> scripts = new LinkedHashMap<>();
            scripts.put("00-init.sql", Path.of("postgres-init", bd.carpetaInit(), "00-init.sql"));
            scripts.put("01-schema.sql", Path.of("db", bd.carpetaDb(), "01." + bd.prefijo() + "-schema.sql"));
            scripts.put("02-data.sql", Path.of("db", bd.carpetaDb(), "02." + bd.prefijo() + "-data.sql"));

            if (i > 0) {
                yaml.append("---\n");
            }
            yaml.append("apiVersion: v1\n")
                .append("kind: ConfigMap\n")
                .append("metadata:\n")
                .append("  name: postgres-").append(bd.nombre()).append("-init\n")
                .append("  namespace: sigclin\n")
                .append("  labels:\n")
                .append("    app.kubernetes.io/part-of: sigclin\n")
                .append("    app.kubernetes.io/component: base-datos\n")
                .append("data:\n");
            for (Map.Entry<String, Path> script : scripts.entrySet()) {
                String origen = script.getValue().toString().replace('\\', '/');
                yaml.append("  # ").append(origen).append('\n')
                    .append("  ").append(script.getKey()).append(": ");
                bloqueLiteral(yaml, leer(raiz.resolve(script.getValue())), origen);
            }
        }

        Path destino = raiz.resolve(Path.of("k8s", "03-postgres-init-sql.yaml"));
        Files.writeString(destino, yaml.toString(), StandardCharsets.UTF_8);
        System.out.println("Generado " + raiz.relativize(destino).toString().replace('\\', '/'));
    }

    /** Quita el BOM (YAML no lo admite dentro de un valor; psql lo ignora) y deja saltos de línea LF. */
    static String leer(Path archivo) throws IOException {
        String texto = Files.readString(archivo, StandardCharsets.UTF_8);
        if (texto.startsWith("﻿")) {
            texto = texto.substring(1);
        }
        return texto.replace("\r\n", "\n").replace('\r', '\n');
    }

    /** Escribe el texto como bloque literal de YAML, conservando exactamente su contenido. */
    static void bloqueLiteral(StringBuilder yaml, String texto, String origen) {
        for (int i = 0; i < texto.length(); i++) {
            char c = texto.charAt(i);
            boolean admitido = c == '\n' || c == '\t'
                    || (c >= 0x20 && c != 0x7F && (c < 0x80 || c > 0x9F) && c != '﻿');
            if (!admitido) {
                throw new IllegalArgumentException(origen + ": carácter no admitido en YAML (U+"
                        + String.format("%04X", (int) c) + ")");
            }
        }
        if (texto.isEmpty()) {
            yaml.append("\"\"\n");
            return;
        }

        int finales = 0;
        while (finales < texto.length() && texto.charAt(texto.length() - 1 - finales) == '\n') {
            finales++;
        }
        String chomping = finales == 0 ? "-" : finales == 1 ? "" : "+";
        String primeraConTexto = texto.lines().filter(l -> !l.isEmpty()).findFirst().orElse("");
        // Si la primera línea con texto empieza con espacios, YAML necesita la sangría explícita.
        String sangria = primeraConTexto.startsWith(" ") ? "2" : "";
        yaml.append('|').append(sangria).append(chomping).append('\n');

        String cuerpo = finales == 0 ? texto : texto.substring(0, texto.length() - 1);
        for (String linea : cuerpo.split("\n", -1)) {
            if (linea.isEmpty()) {
                yaml.append('\n');
            } else {
                yaml.append("    ").append(linea).append('\n');
            }
        }
    }
}
