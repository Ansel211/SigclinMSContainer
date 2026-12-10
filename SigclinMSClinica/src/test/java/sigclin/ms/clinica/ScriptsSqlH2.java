package sigclin.ms.clinica;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

/**
 * Ejecuta en H2 (modo PostgreSQL) los mismos scripts que docker-compose monta en
 * /docker-entrypoint-initdb.d, para comprobar que coinciden con las entidades JPA.
 */
public final class ScriptsSqlH2 {

    private ScriptsSqlH2() {
    }

    /**
     * Crea la base en memoria {@code nombreBd}, ejecuta los scripts (rutas relativas a la
     * raíz de SigclinMSContainer) y devuelve la URL JDBC para Spring.
     */
    public static String cargar(String nombreBd, String... scripts) {
        String url = "jdbc:h2:mem:" + nombreBd
                + ";MODE=PostgreSQL;DATABASE_TO_LOWER=TRUE;DEFAULT_NULL_ORDERING=HIGH;DB_CLOSE_DELAY=-1";
        Path raiz = raizDelProyecto();
        try (Connection conexion = DriverManager.getConnection(url, "sa", "");
             Statement st = conexion.createStatement()) {
            // H2 no trae setval() ni el tipo inet de PostgreSQL (auditoria.evento.ip_origen)
            st.execute("CREATE ALIAS IF NOT EXISTS SETVAL FOR '" + ScriptsSqlH2.class.getName() + ".setval'");
            st.execute("CREATE DOMAIN IF NOT EXISTS INET AS VARCHAR(45)");
            for (String script : scripts) {
                String ruta = raiz.resolve(script).toAbsolutePath().toString().replace('\\', '/');
                // RUNSCRIPT ignora el BOM UTF-8 de los .sql (psql también lo hace)
                st.execute("RUNSCRIPT FROM '" + ruta.replace("'", "''") + "' CHARSET 'UTF-8'");
            }
        } catch (SQLException e) {
            throw new IllegalStateException("No se pudieron ejecutar los scripts SQL en H2: " + e.getMessage(), e);
        }
        return url;
    }

    /** Equivalente a setval(secuencia, valor) de PostgreSQL: el siguiente nextval será valor + 1. */
    public static long setval(Connection conexion, String secuencia, long valor) throws SQLException {
        if (!secuencia.matches("[A-Za-z0-9_.]+")) {
            throw new SQLException("Nombre de secuencia inválido: " + secuencia);
        }
        try (Statement st = conexion.createStatement()) {
            st.execute("ALTER SEQUENCE " + secuencia + " RESTART WITH " + (valor + 1));
        }
        return valor;
    }

    /** Sube desde el directorio de trabajo hasta encontrar las carpetas db/ y postgres-init/. */
    private static Path raizDelProyecto() {
        Path actual = Paths.get("").toAbsolutePath();
        for (Path p = actual; p != null; p = p.getParent()) {
            if (Files.isDirectory(p.resolve("db")) && Files.isDirectory(p.resolve("postgres-init"))) {
                return p;
            }
        }
        throw new IllegalStateException("No se encontró la carpeta db/ subiendo desde " + actual);
    }
}
