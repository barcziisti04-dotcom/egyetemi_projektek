package com.team1.mini_transport_tycoon.model;

// Bevétel egy adott helyen (pl. rakomány leadása), a térképen „+$összeg” feliratként jelenik meg
public record MoneyEvent(Position position, int amount) {
}
