import java.io.*;
import java.net.*;

/**
 * Gestiona la conexion de un jugador: socket, entrada/salida, nick y puntuacion.
 */
public class ClientHandler {

    private Socket socket;
    private BufferedReader entrada;
    private PrintWriter salida;
    private String nick;
    private int puntuacion;

    public ClientHandler(Socket socket) throws IOException {
        this.socket = socket;
        this.entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        this.salida = new PrintWriter(socket.getOutputStream(), true);
        this.puntuacion = 0;
    }

    /** Pide el nick al cliente y lo almacena. */
    public void pedirNick() throws IOException {
        salida.println("NICK");
        String nick = entrada.readLine();
        if (nick == null || nick.trim().isEmpty()) nick = "Jugador";
        this.nick = nick.trim();
    }

    /** Envia un mensaje al cliente. */
    public void enviar(String mensaje) {
        salida.println(mensaje);
    }

    /** Lee una linea del cliente con timeout en milisegundos. Devuelve null si se agota. */
    public String leerConTimeout(int timeoutMs) {
        try {
            socket.setSoTimeout(timeoutMs);
            String linea = entrada.readLine();
            socket.setSoTimeout(0);
            return linea;
        } catch (Exception e) {
            return null;
        }
    }

    public String getNick() { return nick; }
    public int getPuntuacion() { return puntuacion; }
    public void sumarPunto() { puntuacion++; }

    public void cerrar() {
        try { socket.close(); } catch (IOException e) {}
    }
}
