package mk.ukim.finki.wp.lab.service;

import mk.ukim.finki.wp.lab.model.Team;

import java.util.List;

public interface TeamService {
    List<Team> listTeams();
    Team findById(Long id);
    Team addPlayerToTeam(Long teamId, Long playerId);
    List<Team> findAllByLeague(Long leagueId);
    Team create(String name, String city, Long leagueId);
    Team update(Long id, String name, String city, Long leagueId);
    void deleteById(Long id);
    boolean canEdit(Long teamId, String username, boolean isAdmin);
    List<Team> findAllByManagerUsername(String username);
}
