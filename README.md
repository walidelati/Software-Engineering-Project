# Galaxy Trucker – gioco multigiocatore client-server in Java

<p align="center">
  <img src="src/main/resources/Images/galaxy_trucker_cover.jpg" alt="Galaxy Trucker Cover" width="400"/>
</p>

Versione digitale del gioco da tavolo *Galaxy Trucker*, sviluppata come prova finale del corso di **Ingegneria del Software** al Politecnico di Milano (A.A. 2024/2025). Il progetto era pensato per un gruppo; l'ho sviluppato interamente da solo.

Da 1 a 4 giocatori si collegano a un server tramite rete TCP/IP, costruiscono la propria nave con le tessere e affrontano una fase di volo con eventi casuali.

## Cosa contiene

- **Server TCP multi-client**: un thread per ogni client collegato, messaggi broadcast a tutti i giocatori e richieste di scelta mirate al singolo giocatore.
- **Protocollo JSON** progettato e documentato da me: comandi client → server, risposte, notifiche ed errori ([documentazione](docs/Client_Server.pdf)).
- **Architettura a livelli**: `model` (regole e stato del gioco), `controller` (fasi di gioco), `network` (server e connessioni), `view` (interfaccia testuale).
- **Gestione delle disconnessioni**: se un giocatore cade, la partita viene chiusa in modo pulito e gli altri vengono avvisati.
- **272 test JUnit 5** sulla logica più critica: validazione della nave, risoluzione degli eventi, gestione del carico.

| | |
|---|---|
| Linguaggio | Java |
| Build | Maven |
| Test | JUnit 5 |
| JSON | Gson, Jackson |
| Interfaccia | testuale (TUI) |
| Dimensione | ~8.200 righe di codice, 57 classi + 50 file di test |

## Come avviarlo

Requisiti: Java 21 (o la versione indicata nel `pom.xml`) e Maven.

```bash
# compilazione e test
./mvnw clean package

# avvio del server
java -jar target/Galaxy_Trucker-server-1.0-SNAPSHOT.jar

# avvio di un client (uno per giocatore)
java -jar target/Galaxy_Trucker-client-1.0-SNAPSHOT.jar
```

## Come si gioca

Il server ascolta su `localhost`, porta `12345`. Ogni client chiede un identificativo (es. `P1`) e poi accetta i comandi come righe JSON. Due comandi speciali: `ship` mostra la tua nave, `exit` chiude il client.

I valori come colori, modalità e orientamento sono stringhe e vanno tra virgolette; maiuscole e minuscole sono indifferenti.

### Entrare in partita

```json
{"command": "join", "name": "Walid", "color": "YELLOW", "mode": "TEST_FLIGHT", "maxPlayers": 1, "initialCredits": 0}
```

- `color`: `RED`, `BLUE`, `GREEN`, `YELLOW`
- `mode`: `TEST_FLIGHT` oppure `LEVEL_2` (richiesti, con `maxPlayers` da 1 a 4, solo al primo giocatore)

### Fase di costruzione

| Comando | Esempio |
|---|---|
| Stato del giocatore | `{"command": "getstate"}` |
| Pesca una tessera | `{"command": "drawrandomtile"}` |
| Piazza la tessera in mano | `{"command": "placetile", "x": 3, "y": 3, "orientation": "UP"}` |
| Prenota la tessera in mano | `{"command": "reservetile"}` |
| Scarta la tessera in mano | `{"command": "discardtile"}` |
| Vedi le tessere scartate | `{"command": "getdiscardedtiles"}` |
| Prendi una tessera scartata | `{"command": "takediscardedtile", "tileImage": "126.png"}` |
| Vedi le tessere prenotate | `{"command": "getreservedtiles"}` |
| Piazza una tessera prenotata | `{"command": "placereservedtile", "tileImage": "126.png", "x": 2, "y": 2, "orientation": "UP"}` |
| Sbircia una pila di eventi (solo `LEVEL_2`) | `{"command": "peekeventpile", "pileIndex": 0}` |
| Gira la clessidra (solo `LEVEL_2`) | `{"command": "fliphourglass"}` |
| Termina la costruzione | `{"command": "finishconstruction"}` |

`orientation` può essere `UP`, `DOWN`, `LEFT`, `RIGHT`; `pileIndex` va da 0 a 2.

### Rispondere alle scelte del server

Quando il server chiede una decisione invia un `choiceContextId`: va copiato nella risposta.

```json
{"command": "makechoice", "choiceContextId": "<id ricevuto>", "choiceType": "BOOLEAN_CHOICE", "responseBoolean": true}
{"command": "makechoice", "choiceContextId": "<id ricevuto>", "choiceType": "ALIEN_SELECTION", "details": {"alienColor": "PURPLE"}}
{"command": "makechoice", "choiceContextId": "<id ricevuto>", "choiceType": "PLANET_SELECTION", "details": {"planetId": 1}}
{"command": "makechoice", "choiceContextId": "<id ricevuto>", "choiceType": "CARGO_SELECTION", "details": {"selectedCargo": ["RED", "BLUE"]}}
```

- `alienColor`: `PURPLE` o `BROWN` (vuoto per nessuno)
- `planetId`: `-1` per non atterrare

## Struttura

```
src/main/java/it/polimi/galaxy_trucker/
├── model/        regole del gioco: nave, tessere, eventi, risorse
├── controller/   fasi di costruzione e volo, scelte dei giocatori
├── network/      GameServer, ClientHandler, ServerBroadcaster
└── view/         GameTui (client testuale)
src/test/java/    test JUnit
docs/             protocollo client-server, UML, JavaDoc
```

## Sviluppi futuri

- Interfaccia grafica (JavaFX) con le immagini di carte e tessere

---
*Galaxy Trucker è un gioco di Vlaada Chvátil pubblicato da Czech Games Edition / Cranio Creations. Questo è un progetto universitario senza scopo commerciale.*
