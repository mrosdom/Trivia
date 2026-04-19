# Trivia en Red — Sockets en Java

Aplicacion cliente-servidor en Java que permite jugar a una trivia en tiempo real entre varios jugadores conectados en la misma red local.

## Reglas del juego

- El servidor admite hasta **10 jugadores** simultaneos.
- Cada jugador se identifica con un **nick** al conectarse.
- La trivia consta de **5 preguntas** tipo test con 4 opciones (a, b, c, d).
- Todos los jugadores reciben las preguntas **al mismo tiempo**.
- Cada jugador tiene **30 segundos** para responder cada pregunta.
- Respuesta correcta = **+1 punto**. Incorrecta o fuera de tiempo = 0 puntos.
- Tras cada pregunta se muestra un **ranking actualizado**.
- Al final se anuncia el **ganador** en todos los clientes y en el servidor.

## Requisitos

- **Java JDK 8** o superior.
- Todos los equipos deben estar en la **misma red local**.

## Compilacion

```bash
cd Trivia
javac -d bin src/*.java
```

## Ejecucion

### 1. Iniciar el servidor

```bash
java -cp bin TriviaServer
```

### 2. Conectar clientes

```bash
java -cp bin TriviaClient <IP_DEL_SERVIDOR>
```

Para probar en local:

```bash
java -cp bin TriviaClient localhost
```

### 3. Iniciar la partida

En la consola del servidor, escribir:

```
START
```

## Protocolo de comunicacion

| Direccion | Mensaje | Descripcion |
|-----------|---------|-------------|
| S → C | `NICK` | Solicitar nick |
| C → S | `<nick>` | Nick del jugador |
| S → C | `BIENVENIDO\|nick` | Confirmacion |
| S → C | `ESPERA` | Esperando inicio |
| S → C | `INICIO\|texto` | Comienza la partida |
| S → C | `PREGUNTA\|n\|enunciado\|opA\|opB\|opC\|opD` | Pregunta |
| C → S | `RESPUESTA\|letra` | Respuesta (a/b/c/d) |
| S → C | `RESULTADO\|CORRECTO/INCORRECTO\|detalle` | Resultado |
| S → C | `TIEMPO_AGOTADO\|detalle` | Tiempo agotado |
| S → C | `RANKING\|nick1:pts1\|nick2:pts2\|...` | Ranking parcial |
| S → C | `FIN\|nick1:pts1\|nick2:pts2\|...` | Resultado final |

## Estructura del proyecto

```
Trivia/
├── src/
│   ├── TriviaServer.java    # Servidor principal
│   ├── ClientHandler.java   # Gestiona la conexion de cada jugador
│   └── TriviaClient.java    # Cliente del jugador
├── bin/                      # Clases compiladas
└── README.md
```
