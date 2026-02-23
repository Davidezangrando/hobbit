package app.business;

import org.java_websocket.WebSocket;
import org.json.JSONArray;
import org.json.JSONObject;

import app.bean.Giocatore;
import app.bean.Ostacolo;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class GameService {

    // Mappa: Associa una connessione a un Giocatore
    private Map<WebSocket, Giocatore> giocatori = new HashMap<>();
    private List<Ostacolo> listaOstacoli = new ArrayList<>();

    public GameService() {
        inizializzaOstacoli();
    }

    private void inizializzaOstacoli() {
        listaOstacoli.add(new Ostacolo("chest", 1, 1));
        listaOstacoli.add(new Ostacolo("rock", 6, 6));
        listaOstacoli.add(new Ostacolo("rock", 3, 4));
        listaOstacoli.add(new Ostacolo("rock", 4, 3));
    }

    // --- GESTIONE GIOCATORI ---

    public void loginGiocatore(WebSocket conn, String nome) {
        Giocatore nuovo = new Giocatore(nome);
        giocatori.put(conn, nuovo);
        
        // Rispondo solo a lui "Login OK"
        JSONObject res = new JSONObject();
        res.put("comando", "login");
        res.put("status", "ok");
        conn.send(res.toString());

        System.out.println("Utente loggato: " + nome);
        
        // Dico a tutti che è arrivato uno nuovo
        broadcastStatoPartita();
    }

    public void rimuoviGiocatore(WebSocket conn) {
        if (giocatori.containsKey(conn)) {
            System.out.println("Rimosso giocatore: " + giocatori.get(conn).getNome());
            giocatori.remove(conn);
            broadcastStatoPartita(); // Aggiorno la mappa agli altri
        }
    }

    public void muoviGiocatore(WebSocket conn, String direzione) {
        Giocatore g = giocatori.get(conn);
        if (g == null) return;

        int nextX = g.getX();
        int nextY = g.getY();

        switch (direzione) {
            case "su":       nextY--; break;
            case "giu":      nextY++; break;
            case "sinistra": nextX--; break;
            case "destra":   nextX++; break;
        }

        // 1. Regola di Business: Controllo bordi (0-7)
     // 1. Regola di Business: Controllo bordi aggiornati (8 colonne, 100 righe)
        if (nextX < 0 || nextX > 7 || nextY < 0 || nextY > 99) return;

        // 2. Regola di Business: Controllo Ostacoli
        for (Ostacolo o : listaOstacoli) {
            if (o.getX() == nextX && o.getY() == nextY) return; // Muro colpito
        }

        // Aggiorno posizione
        g.setX(nextX);
        g.setY(nextY);

        // Notifico tutti del cambiamento
        broadcastStatoPartita();
    }

    // --- GESTIONE DATI INFORMATIVI ---

    public void inviaPosizioneSingola(WebSocket conn) {
        Giocatore g = giocatori.get(conn);
        if (g != null) {
            JSONObject res = new JSONObject();
            res.put("comando", "posizione");
            res.put("nome", g.getNome());
            res.put("x", g.getX());
            res.put("y", g.getY());
            conn.send(res.toString());
        }
    }

    public void inviaListaOstacoli(WebSocket conn) {
        JSONObject res = new JSONObject();
        res.put("comando", "ostacoli");
        
        JSONArray arr = new JSONArray();
        for (Ostacolo o : listaOstacoli) {
            JSONObject obs = new JSONObject();
            obs.put("tipo", o.getTipo());
            obs.put("x", o.getX());
            obs.put("y", o.getY());
            arr.put(obs);
        }
        res.put("posizioni", arr);
        conn.send(res.toString());
    }

    // Metodo centrale per aggiornare TUTTI i client
    private void broadcastStatoPartita() {
        JSONObject res = new JSONObject();
        res.put("comando", "posizioneTutti");
        
        JSONArray arr = new JSONArray();
        for (Giocatore g : giocatori.values()) {
            JSONObject u = new JSONObject();
            u.put("nome", g.getNome());
            u.put("x", g.getX());
            u.put("y", g.getY());
            arr.put(u);
        }
        res.put("utenti", arr);

        // Ciclo su tutte le connessioni attive e invio
        for (WebSocket ws : giocatori.keySet()) {
            if (ws.isOpen()) {
                ws.send(res.toString());
            }
        }
    }
}