package mk.ukim.finki.wp.lab.service.impl;

import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

@Service
public class TeamServiceImpl implements TeamService
{
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final LeagueRepository leagueRepository;

    public TeamServiceImpl(TeamRepository teamRepository, PlayerRepository playerRepository,
                           LeagueRepository leagueRepository)
    {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.leagueRepository = leagueRepository;
    }


    @Override
    public List<Team> listTeams() {
        return teamRepository.findAll();
    }

    @Override
    public Team findById(Long id) {
        return teamRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));
    }

    @Override
    public Team addPlayerToTeam(Long teamId, String playerId)
    {
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));

        if (playerId == null || playerId.isBlank()) {
            throw new IllegalArgumentException("Player not selected");
        }

        Player player = playerRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Player not found"));


        for (Team existingTeam : teamRepository.findAll())
        {
            boolean alreadyExists = existingTeam.getPlayers()
                    .stream()
                    .anyMatch(p -> p.getPlayerId().equals(playerId));

            if(alreadyExists)
            {
                throw new IllegalArgumentException("Player already plays for " + existingTeam.getName());
            }
        }

        boolean jerseyTaken = team.getPlayers().stream().anyMatch(p -> p.getJerseyNumber() == player.getJerseyNumber());

        if (jerseyTaken)
        {
            throw new IllegalArgumentException("Jersey number " + player.getJerseyNumber() + " is already taken in this team");
        }

        team.getPlayers().add(player);

        return teamRepository.save(team);
    }

    @Override
    public Team create(String name, String city, Long leagueId) {
        validateTeamFields(name, city);
        League league = findLeague(leagueId);

        Long id = teamRepository.findAll().stream()
                .mapToLong(Team::getId)
                .max()
                .orElse(0L) + 1;

        Team team = new Team(id, name.trim(), city.trim(), new ArrayList<>(), league);
        return teamRepository.save(team);
    }

    @Override
    public Team update(Long id, String name, String city, Long leagueId) {
        Team team = findById(id);
        validateTeamFields(name, city);
        League league = findLeague(leagueId);

        // Only update these fields; keep the ID and existing players.
        team.setName(name.trim());
        team.setCity(city.trim());
        team.setLeague(league);
        return teamRepository.save(team);
    }

    @Override
    public void deleteById(Long id) {
        teamRepository.deleteById(id);
    }

    private void validateTeamFields(String name, String city) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Team name is required");
        }
        if (city == null || city.isBlank()) {
            throw new IllegalArgumentException("City is required");
        }
    }

    private League findLeague(Long leagueId) {
        return leagueRepository.findById(leagueId)
                .orElseThrow(() -> new IllegalArgumentException("League not found"));
    }
}
