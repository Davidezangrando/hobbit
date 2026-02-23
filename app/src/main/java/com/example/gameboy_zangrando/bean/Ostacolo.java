package com.example.gameboy_zangrando.bean;

public class Ostacolo {
    private String tipo;
    private int x;
    private int y;

    public Ostacolo(String tipo, int x, int y) {
        this.tipo = tipo;
        this.x = x;
        this.y = y;
    }

    public int getX() { return x; }
    public int getY() { return y; }
}
