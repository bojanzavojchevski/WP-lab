package mk.ukim.finki.wp.lab.service;

import mk.ukim.finki.wp.lab.model.League;

import java.util.List;

public interface LeagueService {
    List<League> listLeagues();
    void deleteById(Long id);
    League findByManagerUsername(String username);
}
