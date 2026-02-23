package com.example.gameboy_zangrando;

import android.os.Bundle;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import java.util.ArrayList;
import java.util.List;

// Importiamo i nostri nuovi Layer
import com.example.gameboy_zangrando.bean.Giocatore;
import com.example.gameboy_zangrando.bean.Ostacolo;
import com.example.gameboy_zangrando.business.GameListener;
import com.example.gameboy_zangrando.business.GameLogic;
import com.example.hobbit.R;

public class MainActivity extends AppCompatActivity implements GameListener {

    // UI
    ArrayList<ImageView> mappa = new ArrayList<>();
    Button btnSu, btnSx, btnGiu, btnDx, btnRestart;

    // Riferimento alla Business Logic
    private GameLogic gameLogic;

    // NOME GIOCATORE (Cambia questo per il secondo telefono!)
    private String MIO_NOME = "Player1";

    private static final int COLONNE = 8;
    private static final int RIGHE = 100;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeGridViews(); // (Il metodo lungo che popola 'mappa')
        collegaBottoni();

        // Inizializzo il layer di business
        gameLogic = new GameLogic(this, MIO_NOME);
        gameLogic.connetti();
    }

    private void collegaBottoni() {
        btnSu = findViewById(R.id.btnUp);
        btnSx = findViewById(R.id.btnSx);
        btnGiu = findViewById(R.id.btnDown);
        btnDx = findViewById(R.id.btnDx);
        btnRestart = findViewById(R.id.btnRestart);

        // La UI delega la logica alla classe Business
        btnSu.setOnClickListener(v -> gameLogic.inviaMossa("su"));
        btnSx.setOnClickListener(v -> gameLogic.inviaMossa("sinistra"));
        btnGiu.setOnClickListener(v -> gameLogic.inviaMossa("giu"));
        btnDx.setOnClickListener(v -> gameLogic.inviaMossa("destra"));

        btnRestart.setOnClickListener(v -> {
            // Restart logica (opzionale)
            Toast.makeText(this, "Restart...", Toast.LENGTH_SHORT).show();
        });
    }

    // --- IMPLEMENTAZIONE INTERFACCIA GAMELISTENER ---
    // Questi metodi vengono chiamati dalla Business Logic quando succede qualcosa

    @Override
    public void onConnessioneAvvenuta() {
        runOnUiThread(() -> Toast.makeText(this, "Connesso al Server!", Toast.LENGTH_SHORT).show());
    }

    @Override
    public void onErrore(String messaggio) {
        runOnUiThread(() -> Toast.makeText(this, "Errore: " + messaggio, Toast.LENGTH_LONG).show());
    }

    @Override
    public void onAggiornamentoStato(List<Giocatore> giocatori, List<Ostacolo> ostacoli) {
        // La logica ci passa i dati puliti (Beans). Noi dobbiamo solo disegnare.
        runOnUiThread(() -> ridisegnaGriglia(giocatori, ostacoli));
    }

    // --- METODI GRAFICI PRIVATI ---

    private void ridisegnaGriglia(List<Giocatore> giocatori, List<Ostacolo> ostacoli) {
        // 1. Pulisco tutto (Grigio)
        for (ImageView img : mappa) {
            img.setBackgroundColor(0xFFAAAAAA);
        }

        // 2. Disegno Ostacoli (Rosso)
        for (Ostacolo o : ostacoli) {
            coloraCella(o.getX(), o.getY(), 0xFFFF0000);
        }

        // 3. Disegno Giocatori
        for (Giocatore g : giocatori) {
            if (g.getNome().equals(MIO_NOME)) {
                coloraCella(g.getX(), g.getY(), 0xFF2196F3); // Blu (Io)
            } else {
                coloraCella(g.getX(), g.getY(), 0xFF4CAF50); // Verde (Altri)
            }
        }
    }

    private void initializeGridViews() {
        LinearLayout campoDinamico = findViewById(R.id.campoDinamico);

        for (int r = 0; r < RIGHE; r++) {
            // 1. Creo una nuova riga orizzontale
            LinearLayout rigaLayout = new LinearLayout(this);
            rigaLayout.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
            rigaLayout.setOrientation(LinearLayout.HORIZONTAL);

            // 2. Aggiungo le colonne (le celle) a questa riga
            for (int c = 0; c < COLONNE; c++) {
                ImageView img = new ImageView(this);

                // Imposto i parametri grafici (equivale a layout_weight="1", layout_height="120px")
                // Il 120 è l'altezza in pixel di ogni cella. Puoi aumentarlo o diminuirlo!
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, 120);
                params.weight = 1;
                params.setMargins(2, 2, 2, 2); // Il bordo tra le celle
                img.setLayoutParams(params);
                img.setBackgroundColor(0xFFAAAAAA);

                // Aggiungo la cella alla riga
                rigaLayout.addView(img);

                // E la salvo nel nostro ArrayList globale (esattamente come facevi prima!)
                mappa.add(img);
            }

            // 3. Aggiungo la riga finita al campo principale
            campoDinamico.addView(rigaLayout);
        }
    }

    private void coloraCella(int x, int y, int colore) {
        // ATTENZIONE: Qui ho aggiornato i limiti con le nostre nuove costanti!
        if (x >= 0 && x < COLONNE && y >= 0 && y < RIGHE) {
            int index = (y * COLONNE) + x;
            if (index < mappa.size()) {
                mappa.get(index).setBackgroundColor(colore);
            }
        }
    }
}