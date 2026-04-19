import java.io.*;
import java.net.*;
import java.util.*;

/**
 * Servidor de Trivia en Red.
 * Admite hasta 10 jugadores. Al escribir START comienza la partida de 5 preguntas.
 */
public class TriviaServer {

    static final int PUERTO = 12345;
    static final int MAX_JUGADORES = 10;
    static final int TIMEOUT_MS = 30000; // 30 segundos por pregunta

    // Lista de jugadores conectados
    static List<ClientHandler> jugadores = new ArrayList<>();

    // Preguntas: cada fila = {enunciado, opA, opB, opC, opD, respuesta_correcta}
    static String[][] preguntas = {
        {"¿Que lenguaje de programacion creo James Gosling en 1995?",
         "Python", "Java", "C++", "JavaScript", "b"},

        {"¿Que protocolo de transporte garantiza la entrega ordenada de datos?",
         "UDP", "ICMP", "TCP", "ARP", "c"},

        {"¿Cuantos bits tiene una direccion IPv4?",
         "16", "32", "64", "128", "b"},

        {"¿Que clase de Java se usa para crear un servidor de sockets?",
         "Socket", "DatagramSocket", "ServerSocket", "SocketChannel", "c"},

        {"¿Que patron de diseno permite notificar a otros objetos de cambios de estado?",
         "Singleton", "Factory", "Observer", "Strategy", "c"}
    };

    public static void main(String[] args) throws Exception {
        ServerSocket servidor = new ServerSocket(PUERTO);
        System.out.println("=== SERVIDOR TRIVIA ===");
        System.out.println("Puerto: " + PUERTO);
        System.out.println("Esperando jugadores... (max " + MAX_JUGADORES + ")");
        System.out.println("Escribe START para iniciar la partida.\n");

        // Hilo que acepta conexiones en segundo plano
        Thread hiloConexiones = new Thread(() -> {
            try {
                while (jugadores.size() < MAX_JUGADORES) {
                    Socket s = servidor.accept();
                    ClientHandler cliente = new ClientHandler(s);
                    cliente.pedirNick();

                    synchronized (jugadores) {
                        jugadores.add(cliente);
                    }

                    cliente.enviar("BIENVENIDO|" + cliente.getNick());
                    cliente.enviar("ESPERA");
                    System.out.println("Conectado: " + cliente.getNick() + " (" + jugadores.size() + "/" + MAX_JUGADORES + ")");
                }
            } catch (IOException e) {
                // Se cierra al iniciar partida o por error
            }
        });
        hiloConexiones.setDaemon(true);
        hiloConexiones.start();

        // Esperar comando START del administrador
        Scanner sc = new Scanner(System.in);
        while (true) {
            String cmd = sc.nextLine().trim();
            if (cmd.equalsIgnoreCase("START")) {
                if (jugadores.isEmpty()) {
                    System.out.println("No hay jugadores conectados. Espera a que se conecte al menos uno.");
                } else {
                    break;
                }
            } else {
                System.out.println("Comando no reconocido. Escribe START.");
            }
        }

        System.out.println("\nPartida iniciada con " + jugadores.size() + " jugador(es)!\n");
        enviarATodos("INICIO|La partida comienza ahora!");

        // Bucle de preguntas
        for (int p = 0; p < preguntas.length; p++) {
            String[] preg = preguntas[p];
            int num = p + 1;
            String correcta = preg[5];

            System.out.println("--- Pregunta " + num + "/" + preguntas.length + " ---");
            System.out.println(preg[0]);
            System.out.println("Respuesta correcta: " + correcta + "\n");

            // Enviar pregunta a todos
            String msg = "PREGUNTA|" + num + "|" + preg[0] + "|" + preg[1] + "|" + preg[2] + "|" + preg[3] + "|" + preg[4];
            enviarATodos(msg);

            // Recoger respuestas con timeout usando hilos
            String[] respuestas = new String[jugadores.size()];
            Thread[] hilos = new Thread[jugadores.size()];

            for (int i = 0; i < jugadores.size(); i++) {
                final int idx = i;
                hilos[i] = new Thread(() -> {
                    String linea = jugadores.get(idx).leerConTimeout(TIMEOUT_MS);
                    if (linea != null && linea.startsWith("RESPUESTA|")) {
                        String letra = linea.split("\\|")[1].trim().toLowerCase();
                        if (letra.length() == 1 && "abcd".contains(letra)) {
                            respuestas[idx] = letra;
                        }
                    }
                });
                hilos[i].start();
            }

            // Esperar a que todos terminen
            for (Thread h : hilos) {
                try { h.join(TIMEOUT_MS + 2000); } catch (InterruptedException e) {}
            }

            // Evaluar respuestas
            for (int i = 0; i < jugadores.size(); i++) {
                ClientHandler jugador = jugadores.get(i);
                if (respuestas[i] != null && respuestas[i].equals(correcta)) {
                    jugador.sumarPunto();
                    System.out.println("  " + jugador.getNick() + " -> " + respuestas[i] + " CORRECTO");
                    jugador.enviar("RESULTADO|CORRECTO|Respuesta correcta: " + correcta);
                } else if (respuestas[i] != null) {
                    System.out.println("  " + jugador.getNick() + " -> " + respuestas[i] + " INCORRECTO");
                    jugador.enviar("RESULTADO|INCORRECTO|Respuesta correcta: " + correcta);
                } else {
                    System.out.println("  " + jugador.getNick() + " -> TIEMPO AGOTADO");
                    jugador.enviar("TIEMPO_AGOTADO|Respuesta correcta: " + correcta);
                }
            }

            // Mostrar y enviar ranking
            String ranking = generarRanking();
            System.out.println("\n  Ranking: " + ranking + "\n");
            enviarATodos("RANKING|" + ranking);

            // Pausa entre preguntas
            if (p < preguntas.length - 1) {
                Thread.sleep(3000);
            }
        }

        // Resultado final
        String rankingFinal = generarRanking();
        System.out.println("=== RESULTADO FINAL ===");
        System.out.println(rankingFinal.replace("|", " | "));
        System.out.println("GANADOR: " + obtenerGanador());
        System.out.println("=======================\n");

        enviarATodos("FIN|" + rankingFinal);

        // Cerrar conexiones
        for (ClientHandler j : jugadores) {
            j.cerrar();
        }
        servidor.close();
        System.out.println("Servidor cerrado.");
    }

    /** Envia un mensaje a todos los jugadores conectados. */
    static void enviarATodos(String mensaje) {
        for (ClientHandler j : jugadores) {
            j.enviar(mensaje);
        }
    }

    /** Genera el ranking ordenado: nick1:pts1|nick2:pts2|... */
    static String generarRanking() {
        List<ClientHandler> ordenados = new ArrayList<>(jugadores);
        ordenados.sort((a, b) -> b.getPuntuacion() - a.getPuntuacion());

        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < ordenados.size(); i++) {
            if (i > 0) sb.append("|");
            sb.append(ordenados.get(i).getNick()).append(":").append(ordenados.get(i).getPuntuacion());
        }
        return sb.toString();
    }

    /** Devuelve el nick del ganador (el de mayor puntuacion). */
    static String obtenerGanador() {
        int maxPts = -1;
        String ganador = "";
        for (ClientHandler j : jugadores) {
            if (j.getPuntuacion() > maxPts) {
                maxPts = j.getPuntuacion();
                ganador = j.getNick();
            }
        }
        return ganador + " con " + maxPts + " puntos";
    }
}