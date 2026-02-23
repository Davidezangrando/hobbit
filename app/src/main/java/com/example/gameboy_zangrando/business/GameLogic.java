package com.example.gameboy_zangrando.business;

import android.util.Log;
import androidx.annotation.NonNull;
import com.example.gameboy_zangrando.bean.Giocatore;
import com.example.gameboy_zangrando.bean.Ostacolo;
import org.json.JSONArray;
import org.json.JSONException;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;
import okhttp3.WebSocket;
import okhttp3.WebSocketListener;

public class GameLogic {

    private WebSocket webSocket;
    private GameListener listener;
    private String mioNome;

    // Liste locali per mantenere lo stato
    private List<Giocatore> listaGiocatori = new ArrayList<>();
    private List<Ostacolo> listaOstacoli = new ArrayList<>();

    // IP del Server (modifica qui se serve)
    private static final String SERVER_URL = "ws://192.168.107.42:8080";

    public GameLogic(GameListener listener, String mioNome) {
        this.listener = listener;
        this.mioNome = mioNome;
    }

    public void connetti() {
        OkHttpClient client = new OkHttpClient();
        Request request = new Request.Builder().url(SERVER_URL).build();
        webSocket = client.newWebSocket(request, new WebSocketHandler());
    }

    public void inviaMossa(String direzione) {
        inviaJson("muovi", "direzione", direzione);
    }

    public void inviaLogin() {
        JSONObject json = new JSONObject();
        try {
            json.put("comando", "login");
            json.put("nome", mioNome);
            webSocket.send(json.toString());
        } catch (JSONException e) { e.printStackTrace(); }
    }

    public void richiediOstacoli() {
        JSONObject json = new JSONObject();
        try {
            json.put("comando", "ostacoli");
            webSocket.send(json.toString());
        } catch (JSONException e) { e.printStackTrace(); }
    }

    // Helper privato per inviare comandi semplici
    private void inviaJson(String comando, String key, String value) {
        JSONObject json = new JSONObject();
        try {
            json.put("comando", comando);
            if(key != null) json.put(key, value);
            webSocket.send(json.toString());
        } catch (JSONException e) { e.printStackTrace(); }
    }

    // --- Inner Class per gestire il Socket ---
    private class WebSocketHandler extends WebSocketListener {
        @Override
        public void onOpen(@NonNull WebSocket webSocket, @NonNull Response response) {
            // Notifica la UI e fa il login automatico
            if (listener != null) listener.onConnessioneAvvenuta();
            inviaLogin();
            richiediOstacoli();
        }

        @Override
        public void onFailure(@NonNull WebSocket webSocket, @NonNull Throwable t, Response response) {
            if (listener != null) listener.onErrore(t.getMessage());
        }

        @Override
        public void onMessage(@NonNull WebSocket webSocket, @NonNull String text) {
            parseMessaggioServer(text);
        }
    }

    // Parsing JSON separato dalla UI
    private void parseMessaggioServer(String text) {
        try {
            JSONObject json = new JSONObject(text);
            String comando = json.optString("comando");

            boolean layoutChanged = false;

            if (comando.equals("ostacoli")) {
                listaOstacoli.clear();
                JSONArray arr = json.getJSONArray("posizioni");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    listaOstacoli.add(new Ostacolo(obj.optString("tipo"), obj.getInt("x"), obj.getInt("y")));
                }
                layoutChanged = true;
            }
            else if (comando.equals("posizioneTutti")) {
                listaGiocatori.clear();
                JSONArray arr = json.getJSONArray("utenti");
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject obj = arr.getJSONObject(i);
                    listaGiocatori.add(new Giocatore(obj.getString("nome"), obj.getInt("x"), obj.getInt("y")));
                }
                layoutChanged = true;
            }

            // Se qualcosa è cambiato, avviso la Boundary
            if (layoutChanged && listener != null) {
                listener.onAggiornamentoStato(listaGiocatori, listaOstacoli);
            }

        } catch (JSONException e) {
            Log.e("GameLogic", "Errore JSON", e);
        }
    }

    public String getMioNome() { return mioNome; }
}