package mk.ukim.finki.wp.lab.service;

import mk.ukim.finki.wp.lab.model.Player;

import java.util.List;

public interface PlayerService {
    List<Player> listPlayers();
    List<Player> listAvailablePlayers();
    Player findByPlayerId(String playerId);
}
