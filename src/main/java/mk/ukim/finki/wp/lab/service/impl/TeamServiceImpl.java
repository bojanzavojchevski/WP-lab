package mk.ukim.finki.wp.lab.service.impl;

import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class TeamServiceImpl implements TeamService
{
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;

    public TeamServiceImpl(TeamRepository teamRepository, PlayerRepository playerRepository)
    {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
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
}
