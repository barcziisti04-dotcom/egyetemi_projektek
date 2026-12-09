package com.team1.mini_transport_tycoon.model;

public enum LevelItem {
    EMPTY(' '), CITY('C'), INDUSTRY('I'), ROAD('R'), FOREST('F'), WATER('W'), BRIDGE('B'), STATION('S'), GARAGE('G');
    LevelItem(char rep){ representation = rep; }
    public final char representation;
}
