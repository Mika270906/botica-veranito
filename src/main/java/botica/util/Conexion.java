package botica.util;

import botica.exception.AccesoDatosException;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Proxy;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.ArrayDeque;
import java.util.Deque;

/**
 * Conexión a MySQL con un pequeño "pool": en lugar de abrir una conexión nueva por cada consulta
 * (lo más lento de cada pantalla), las conexiones se devuelven al cerrarlas y se reutilizan.
 * El resto del código no cambia: sigue usando try-with-resources con Conexion.obtener().
 */
public final class Conexion {
    private static final String URL = System.getProperty("botica.db.url",
            "jdbc:mysql://localhost:3306/boticaveranito"
            + "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=America/Lima");
    private static final String USUARIO = System.getProperty("botica.db.user", "root");
    // La clave no va en el código: se define con -Dbotica.db.pass=... o con la variable de entorno BOTICA_DB_PASS
    private static final String CLAVE = System.getProperty("botica.db.pass", System.getenv("BOTICA_DB_PASS"));

    // Conexiones libres que se guardan para reutilizar
    private static final int MAX_LIBRES = 6;
    private static final Deque<Connection> libres = new ArrayDeque<>();

    private Conexion() {
    }

    public static Connection obtener() {
        try {
            Connection real = tomarLibre();
            if (real == null) {
                if (CLAVE == null) {
                    throw new AccesoDatosException("Falta la clave de la base de datos: define la variable de entorno "
                            + "BOTICA_DB_PASS o la propiedad -Dbotica.db.pass", null);
                }
                real = DriverManager.getConnection(URL, USUARIO, CLAVE);
            }
            return envolver(real);
        } catch (SQLException e) {
            throw new AccesoDatosException("No se pudo conectar a la base de datos", e);
        }
    }

    /** Abre una conexión por adelantado (al mostrar el login) para que la primera consulta no la espere. */
    public static void precalentar() {
        Thread t = new Thread(() -> {
            try (Connection c = obtener()) {
                c.isValid(1);
            } catch (RuntimeException | SQLException ignorado) {
                // si MySQL está apagado, el error se mostrará cuando se necesite la base de datos
            }
        }, "precalentar-bd");
        t.setDaemon(true);
        t.start();
    }

    private static synchronized Connection tomarLibre() {
        Connection c;
        while ((c = libres.pollFirst()) != null) {
            try {
                if (!c.isClosed() && c.isValid(1)) {
                    return c;
                }
            } catch (SQLException ignorado) {
                // conexión vencida: se descarta
            }
            cerrarSilencioso(c);
        }
        return null;
    }

    // La conexión que recibe el código es un envoltorio: close() la devuelve al pool en vez de cerrarla
    private static Connection envolver(Connection real) {
        final boolean[] devuelta = {false};
        return (Connection) Proxy.newProxyInstance(Connection.class.getClassLoader(),
                new Class<?>[]{Connection.class}, (proxy, metodo, args) -> {
                    switch (metodo.getName()) {
                        case "close":
                            if (!devuelta[0]) {
                                devuelta[0] = true;
                                devolver(real);
                            }
                            return null;
                        case "isClosed":
                            return devuelta[0] || real.isClosed();
                        default:
                            if (devuelta[0]) {
                                throw new SQLException("La conexión ya fue cerrada");
                            }
                            try {
                                return metodo.invoke(real, args);
                            } catch (InvocationTargetException e) {
                                throw e.getCause();
                            }
                    }
                });
    }

    private static void devolver(Connection real) {
        try {
            if (real.isClosed()) {
                return;
            }
            if (!real.getAutoCommit()) {
                real.rollback();            // lo que no se confirmó no se arrastra a la siguiente consulta
                real.setAutoCommit(true);
            }
            real.clearWarnings();
            synchronized (Conexion.class) {
                if (libres.size() < MAX_LIBRES) {
                    libres.addFirst(real);
                    return;
                }
            }
            real.close();
        } catch (SQLException e) {
            cerrarSilencioso(real);
        }
    }

    private static void cerrarSilencioso(Connection c) {
        try {
            c.close();
        } catch (SQLException ignorado) {
            // nada que hacer
        }
    }
}

