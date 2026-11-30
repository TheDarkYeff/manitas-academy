import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;

/**
 * Proxy TCP mínimo para arranques lentos en Vercel.
 *
 * <p>Abre $PORT en cuanto arranca el contenedor (Vercel solo espera ~28 s a
 * que el puerto acepte conexiones) y reenvía el tráfico a $BACKEND_PORT.
 * Si Spring Boot todavía no está listo, la conexión se mantiene hasta que
 * lo esté, en vez de devolver un error. La primera petición puede tardar lo
 * que tarde el arranque de la app; Vercel permite hasta 300 s por petición.</p>
 */
public final class PortProxy {

    private static final int ESPERA_MAXIMA_SEGUNDOS = 110;

    public static void main(String[] args) throws Exception {
        int puerto = Integer.parseInt(env("PORT", "80"));
        int backend = Integer.parseInt(env("BACKEND_PORT", "8081"));

        try (ServerSocket servidor = new ServerSocket(puerto, 200)) {
            System.out.println("PortProxy: escuchando " + puerto + " -> 127.0.0.1:" + backend);
            while (true) {
                Socket cliente = servidor.accept();
                Thread hilo = new Thread(() -> atender(cliente, backend));
                hilo.setDaemon(true);
                hilo.start();
            }
        }
    }

    private static String env(String clave, String defecto) {
        String valor = System.getenv(clave);
        return valor == null || valor.isBlank() ? defecto : valor;
    }

    private static void atender(Socket cliente, int backend) {
        Socket servidor = conectarCuandoEsteListo(backend);
        if (servidor == null) {
            respuestaCalentando(cliente);
            cerrar(cliente);
            return;
        }

        Thread copia = new Thread(() -> copiar(cliente, servidor));
        copia.setDaemon(true);
        copia.start();

        copiar(servidor, cliente);
        cerrar(cliente);
        cerrar(servidor);
    }

    /** Reintenta la conexión con el backend mientras Spring Boot arranca. */
    private static Socket conectarCuandoEsteListo(int backend) {
        long limite = System.currentTimeMillis() + ESPERA_MAXIMA_SEGUNDOS * 1000L;
        while (System.currentTimeMillis() < limite) {
            Socket socket = new Socket();
            try {
                socket.connect(new InetSocketAddress("127.0.0.1", backend), 1000);
                return socket;
            } catch (IOException ignorado) {
                cerrar(socket);
                try {
                    Thread.sleep(200);
                } catch (InterruptedException interrumpido) {
                    Thread.currentThread().interrupt();
                    return null;
                }
            }
        }
        return null;
    }

    /** Túnel de bytes en un sentido; sirve para cualquier método y cuerpo. */
    private static void copiar(Socket desde, Socket hacia) {
        try {
            InputStream entrada = desde.getInputStream();
            OutputStream salida = hacia.getOutputStream();
            entrada.transferTo(salida);
            salida.flush();
        } catch (IOException ignorado) {
            // Un extremo cerró la conexión: termina este lado del túnel.
        }
    }

    private static void respuestaCalentando(Socket cliente) {
        try {
            byte[] cuerpo = "La aplicación sigue iniciando.".getBytes(StandardCharsets.UTF_8);
            OutputStream salida = cliente.getOutputStream();
            salida.write(("HTTP/1.1 503 Service Unavailable\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n"
                    + "Content-Length: " + cuerpo.length + "\r\n"
                    + "Retry-After: 3\r\n"
                    + "Connection: close\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            salida.write(cuerpo);
            salida.flush();
        } catch (IOException ignorado) {
            // El cliente ya se fue.
        }
    }

    private static void cerrar(Socket socket) {
        try {
            socket.close();
        } catch (IOException ignorado) {
            // Nada que cerrar.
        }
    }
}
