package com.example.gameboy_zangrando.business;

import com.example.gameboy_zangrando.bean.Giocatore;
import com.example.gameboy_zangrando.bean.Ostacolo;
import java.util.List;

public interface GameListener {
    void onConnessioneAvvenuta();
    void onErrore(String messaggio);

    void onAggiornamentoStato(List<Giocatore> giocatori, List<Ostacolo> ostacoli);
}
