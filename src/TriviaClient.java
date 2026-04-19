import java.io.*;
import java.net.*;
import java.util.Scanner;

/**
 * Cliente de Trivia en Red.
 * Se conecta al servidor, envia el nick, responde preguntas y muestra resultados.
 * Uso: java TriviaClient <IP_SERVIDOR>
 */
public class TriviaClient {

    public static void main(String[] args) throws Exception {
        String host = "localhost";
        if (args.length > 0) host = args[0];

        System.out.println("Conectando a " + host + ":12345...");
        Socket socket = new Socket(host, 12345);
        BufferedReader entrada = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        PrintWriter salida = new PrintWriter(socket.getOutputStream(), true);
        Scanner sc = new Scanner(System.in);

        // Esperar solicitud de nick
        String linea = entrada.readLine();
        if (linea.equals("NICK")) {
            System.out.print("Introduce tu nick: ");
            String nick = sc.nextLine().trim();
            if (nick.isEmpty()) nick = "Jugador";
            salida.println(nick);
        }

        // Bucle principal: leer mensajes del servidor
        boolean jugando = true;
        while (jugando && (linea = entrada.readLine()) != null) {

            if (linea.startsWith("BIENVENIDO|")) {
                System.out.println("Bienvenido, " + linea.split("\\|")[1] + "!");

            } else if (linea.equals("ESPERA")) {
                System.out.println("Esperando a que el administrador inicie la partida...\n");

            } else if (linea.startsWith("INICIO|")) {
                System.out.println("\n=== " + linea.split("\\|", 2)[1] + " ===\n");

            } else if (linea.startsWith("PREGUNTA|")) {
                // Formato: PREGUNTA|num|enunciado|opA|opB|opC|opD
                String[] partes = linea.split("\\|");
                System.out.println("\n--- Pregunta " + partes[1] + " ---");
                System.out.println(partes[2]);
                System.out.println("  a) " + partes[3]);
                System.out.println("  b) " + partes[4]);
                System.out.println("  c) " + partes[5]);
                System.out.println("  d) " + partes[6]);
                System.out.print("Tu respuesta (a/b/c/d): ");

                // Leer respuesta valida
                String resp = "";
                while (true) {
                    resp = sc.nextLine().trim().toLowerCase();
                    if (resp.length() == 1 && "abcd".contains(resp)) break;
                    System.out.print("No valido. Introduce a, b, c o d: ");
                }
                salida.println("RESPUESTA|" + resp);
                System.out.println("Respuesta enviada: " + resp);

            } else if (linea.startsWith("RESULTADO|")) {
                String[] partes = linea.split("\\|", 3);
                if (partes[1].equals("CORRECTO")) {
                    System.out.println("CORRECTO! " + partes[2]);
                } else {
                    System.out.println("INCORRECTO. " + partes[2]);
                }

            } else if (linea.startsWith("TIEMPO_AGOTADO")) {
                String detalle = linea.contains("|") ? linea.split("\\|", 2)[1] : "";
                System.out.println("Tiempo agotado! " + detalle);

            } else if (linea.startsWith("RANKING|")) {
                System.out.println("\n-- Ranking --");
                String[] jugadores = linea.substring(8).split("\\|");
                for (int i = 0; i < jugadores.length; i++) {
                    String[] info = jugadores[i].split(":");
                    System.out.println("  " + (i + 1) + ". " + info[0] + " - " + info[1] + " pts");
                }
                System.out.println();

            } else if (linea.startsWith("FIN|")) {
                System.out.println("\n=== RESULTADO FINAL ===");
                String[] jugadores = linea.substring(4).split("\\|");
                for (int i = 0; i < jugadores.length; i++) {
                    String[] info = jugadores[i].split(":");
                    System.out.println("  " + (i + 1) + ". " + info[0] + " - " + info[1] + " pts");
                }
                if (jugadores.length > 0) {
                    String[] ganador = jugadores[0].split(":");
                    System.out.println("\nGANADOR: " + ganador[0] + " con " + ganador[1] + " puntos!");
                }
                System.out.println("=======================");
                System.out.println("Gracias por jugar!");
                jugando = false;

            } else if (linea.startsWith("ERROR|")) {
                System.out.println("Error: " + linea.split("\\|", 2)[1]);
                jugando = false;
            }
        }

        socket.close();
    }
}
