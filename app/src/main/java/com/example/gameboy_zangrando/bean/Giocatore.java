package com.example.gameboy_zangrando.bean;

public class Giocatore {
    private String nome;
    private int x;
    private int y;

    public Giocatore(String nome, int x, int y) {
        this.nome = nome;
        this.x = x;
        this.y = y;
    }

    public String getNome() { return nome; }
    public int getX() { return x; }
    public int getY() { return y; }
}