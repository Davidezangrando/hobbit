package app.boundary;

import org.java_websocket.WebSocket;
import org.java_websocket.handshake.ClientHandshake;
import org.java_websocket.server.WebSocketServer;
import org.json.JSONObject;

import app.business.GameService;

import java.net.InetSocketAddress;

public class HobbitServer extends WebSocketServer {

    // Riferimento al Business Layer
    private GameService gameService;

    public HobbitServer(InetSocketAddress address) {
        super(address);
        // Inizializzo la logica di gioco
        this.gameService = new GameService();
    }

    @Override
    public void onStart() {
        System.out.println("Server Hobbit avviato sulla porta " + getPort());
    }

    @Override
    public void onOpen(WebSocket conn, ClientHandshake handshake) {
        System.out.println("Nuova connessione: " + conn.getRemoteSocketAddress());
        // Non faccio nulla qui, aspetto il messaggio di "login"
    }

    @Override
    public void onClose(WebSocket conn, int code, String reason, boolean remote) {
        System.out.println("Disconnessione: " + conn.getRemoteSocketAddress());
        // Avviso il service di rimuovere il giocatore
        gameService.rimuoviGiocatore(conn);
    }

    @Override
    public void onMessage(WebSocket conn, String message) {
        System.out.println("Ricevuto: " + message);
        try {
            // Parsing base del JSON
            JSONObject richiesta = new JSONObject(message);
            String comando = richiesta.optString("comando");

            // Smistamento comandi al Business Layer
            switch (comando) {
                case "login":
                    String nome = richiesta.optString("nome", "Sconosciuto");
                    gameService.loginGiocatore(conn, nome);
                    break;
                    
                case "muovi":
                    String direzione = richiesta.optString("direzione");
                    gameService.muoviGiocatore(conn, direzione);
                    break;
                    
                case "posizione":
                    gameService.inviaPosizioneSingola(conn);
                    break;
                    
                case "ostacoli":
                    gameService.inviaListaOstacoli(conn);
                    break;
                    
                default:
                    System.out.println("Comando non gestito: " + comando);
            }

        } catch (Exception e) {
            e.printStackTrace();
            System.err.println("Errore nel processare il messaggio: " + message);
        }
    }

    @Override
    public void onError(WebSocket conn, Exception ex) {
        ex.printStackTrace();
    }

    // --- MAIN ---
    public static void main(String[] args) {
        String host = "0.0.0.0";
        int port = 8080;

        WebSocketServer server = new HobbitServer(new InetSocketAddress(host, port));
        server.start();
    }
}