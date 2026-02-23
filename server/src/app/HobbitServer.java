package app;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONArray;
import org.json.JSONObject;

import java.net.InetSocketAddress;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// Classe per rappresentare un singolo ostacolo
class Ostacolo {
    String tipo;
    int x, y;
    public Ostacolo(String tipo, int x, int y) {
        this.tipo = tipo;
        this.x = x;
        this.y = y;
    }
}

// Classe per rappresentare un giocatore
class Giocatore {
    String nome;
    int x, y;
    public Giocatore(String nome) {
        this.nome = nome;
        // Posizione di partenza default (es. 0,7 basso sinistra come Android) o 0,0
        this.x = 0;
        this.y = 7; 
    }
}

public class HobbitServer extends WebSocketServer {

    // Mappa per associare ogni connessione (socket) a un giocatore
    private Map<WebSocket, Giocatore> giocatori = new HashMap<>();
    
    // Lista degli ostacoli
    private List<Ostacolo> listaOstacoli = new ArrayList<>();

    public HobbitServer(InetSocketAddress address) {
        super(address);
        inizializzaOstacoli();
    }

    private void inizializzaOstacoli() {
        // Aggiungo ostacoli hardcoded come da esempio
        listaOstacoli.add(new Ostacolo("chest", 1, 1));
        listaOstacoli.add(new Ostacolo("rock", 6, 6));
        listaOstacoli.add(new Ostacolo("rock", 3, 4)); // Aggiunto extra
        listaOstacoli.add(new Ostacolo("rock", 4, 3)); // Aggiunto extra
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("Nuova connessione: " + conn.getRemoteSocketAddress());
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        System.out.println("Connessione chiusa: " + conn.getRemoteSocketAddress());
        giocatori.remove(conn); // Rimuovi giocatore se si disconnette
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        System.out.println("Ricevuto: " + message);
        
        try {
            JSONObject richiesta = new JSONObject(message);
            String comando = richiesta.getString("comando");

            switch (comando) {
                case "login":
                    handleLogin(conn, richiesta);
                    break;
                case "posizione":
                    handleMiaPosizione(conn);
                    break;
                case "posizioneTutti":
                    handlePosizioneTutti(conn);
                    break;
                case "ostacoli":
                    handleOstacoli(conn);
                    break;
                case "muovi":
                    handleMuovi(conn, richiesta);
                    break;
                default:
                    System.out.println("Comando sconosciuto: " + comando);
            }

        } catch (Exception e) {
            e.printStackTrace();
            // Invia errore al client se serve
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        ex.printStackTrace();
    }

    @Override
    public void onStart() {
        System.out.println("Server avviato sulla porta " + getPort());
    }

    // --- GESTIONE DEI COMANDI ---

    private void handleLogin(WebSocket conn, JSONObject req) {
        String nome = req.getString("nome");
        Giocatore nuovoGiocatore = new Giocatore(nome);
        giocatori.put(conn, nuovoGiocatore);

        JSONObject res = new JSONObject();
        res.put("comando", "login");
        res.put("status", "ok");
        conn.send(res.toString());
        
        System.out.println("Utente loggato: " + nome);
        
        // APPENA UNO ENTRA, AVVISA TUTTI!
        broadcastTutti(); 
    }
    
    private void handleMiaPosizione(WebSocket conn) {
        Giocatore g = giocatori.get(conn);
        if (g != null) {
            JSONObject res = new JSONObject();
            res.put("comando", "posizione");
            res.put("nome", g.nome);
            res.put("x", g.x);
            res.put("y", g.y);
            conn.send(res.toString());
        }
    }

    private void handlePosizioneTutti(WebSocket conn) {
        JSONObject res = new JSONObject();
        res.put("comando", "posizioneTutti");
        
        JSONArray arrayUtenti = new JSONArray();
        for (Giocatore g : giocatori.values()) {
            JSONObject utenteJson = new JSONObject();
            utenteJson.put("nome", g.nome);
            utenteJson.put("x", g.x);
            utenteJson.put("y", g.y);
            arrayUtenti.put(utenteJson);
        }
        res.put("utenti", arrayUtenti);
        conn.send(res.toString());
    }

    private void handleOstacoli(WebSocket conn) {
        JSONObject res = new JSONObject();
        res.put("comando", "ostacoli");
        
        JSONArray arrayOstacoli = new JSONArray();
        for (Ostacolo o : listaOstacoli) {
            JSONObject obsJson = new JSONObject();
            obsJson.put("tipo", o.tipo);
            obsJson.put("x", o.x);
            obsJson.put("y", o.y);
            arrayOstacoli.put(obsJson);
        }
        res.put("posizioni", arrayOstacoli);
        conn.send(res.toString());
    }

    private void broadcastTutti() {
        JSONObject res = new JSONObject();
        res.put("comando", "posizioneTutti");
        
        JSONArray arrayUtenti = new JSONArray();
        for (Giocatore g : giocatori.values()) {
            JSONObject utenteJson = new JSONObject();
            utenteJson.put("nome", g.nome);
            utenteJson.put("x", g.x);
            utenteJson.put("y", g.y);
            arrayUtenti.put(utenteJson);
        }
        res.put("utenti", arrayUtenti);
        
        // Manda il messaggio a TUTTI i client connessi
        for(WebSocket ws : giocatori.keySet()) {
            ws.send(res.toString());
        }
    }
    
    private void handleMuovi(WebSocket conn, JSONObject req) {
        Giocatore g = giocatori.get(conn);
        if (g == null) return;

        String direzione = req.getString("direzione");
        int nextX = g.x;
        int nextY = g.y;

        switch (direzione) {
            case "su":       nextY--; break;
            case "giu":      nextY++; break;
            case "sinistra": nextX--; break;
            case "destra":   nextX++; break;
        }

        // Controllo confini
        if (nextX < 0 || nextX > 7 || nextY < 0 || nextY > 7) return;

        // Controllo ostacoli
        for (Ostacolo o : listaOstacoli) {
            if (o.x == nextX && o.y == nextY) return; 
        }

        g.x = nextX;
        g.y = nextY;

        // INVECE DI RISPONDERE SOLO A ME, AGGIORNA TUTTI!
        broadcastTutti();
    }
    
    private void inviaErrore(WebSocket conn, String cmd, String msg) {
        JSONObject err = new JSONObject();
        err.put("comando", cmd);
        err.put("status", "error");
        err.put("messaggio", msg);
        // Per mantenere la compatibilità col client, potresti rimandare la vecchia posizione
        if(giocatori.containsKey(conn)) {
             Giocatore g = giocatori.get(conn);
             JSONObject pos = new JSONObject();
             pos.put("x", g.x);
             pos.put("y", g.y);
             err.put("posizione", pos);
        }
        conn.send(err.toString());
    }

    // --- MAIN ---
    public static void main(String[] args) {
        String host = "0.0.0.0"; // Ascolta su tutte le interfacce di rete
        int port = 8080;

        WebSocketServer server = new HobbitServer(new InetSocketAddress(host, port));
        server.start();
        System.out.println("Server Hobbit in attesa su porta: " + port);
        
        // Mantiene il main vivo
        try {
            // Loop infinito per non chiudere il programma
            while(true) {
                Thread.sleep(1000);
            }
        } catch (InterruptedException e) {
            e.printStackTrace();
        }
    }
}