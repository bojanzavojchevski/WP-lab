package mk.ukim.finki.wp.lab.service.impl;

import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.repository.FavoriteTeamRepository;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class TeamServiceImpl implements TeamService {
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;
    private final LeagueRepository leagueRepository;
    private final FavoriteTeamRepository favoriteTeamRepository;

    public TeamServiceImpl(TeamRepository teamRepository, PlayerRepository playerRepository,
                           LeagueRepository leagueRepository, FavoriteTeamRepository favoriteTeamRepository) {
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
        this.leagueRepository = leagueRepository;
        this.favoriteTeamRepository = favoriteTeamRepository;
    }

    @Override
    public List<Team> listTeams() {
        return teamRepository.findAll();
    }

    @Override
    public List<Team> findAllByLeague(Long leagueId) {
        return teamRepository.findAllByLeague_Id(leagueId);
    }

    @Override
    public List<Team> findAllByManagerUsername(String username) {
        return teamRepository.findAllByLeague_ManagerUsername(username);
    }

    @Override
    public boolean canEdit(Long teamId, String username, boolean isAdmin) {
        if (isAdmin) {
            return true;
        }
        if (teamId == null || username == null) {
            return false;
        }
        return teamRepository.findById(teamId)
                .map(team -> username.equals(team.getLeague().getManagerUsername()))
                .orElse(false);
    }

    @Override
    public Team findById(Long id) {
        if (id == null) {
            throw new IllegalArgumentException("Team not found");
        }
        return teamRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));
    }

    @Override
    @Transactional
    public Team addPlayerToTeam(Long teamId, Long playerId) {
        Team team = findById(teamId);
        if (playerId == null) {
            throw new IllegalArgumentException("Player not selected");
        }
        Player player = playerRepository.findByPlayerId(playerId)
                .orElseThrow(() -> new IllegalArgumentException("Player not found"));

        if (player.getTeam() != null) {
            throw new IllegalArgumentException("Player already plays for " + player.getTeam().getName());
        }
        boolean jerseyTaken = team.getPlayers().stream()
                .anyMatch(p -> p.getJerseyNumber() == player.getJerseyNumber());
        if (jerseyTaken) {
            throw new IllegalArgumentException("Jersey number " + player.getJerseyNumber()
                    + " is already taken in this team");
        }

        player.setTeam(team);
        team.getPlayers().add(player);
        playerRepository.save(player);
        return teamRepository.save(team);
    }

    @Override
    @Transactional
    public Team create(String name, String city, Long leagueId) {
        validateTeamFields(name, city);
        League league = findLeague(leagueId);
        return teamRepository.save(new Team(name.trim(), city.trim(), league));
    }

    @Override
    @Transactional
    public Team update(Long id, String name, String city, Long leagueId) {
        Team team = findById(id);
        validateTeamFields(name, city);
        League league = findLeague(leagueId);
        team.setName(name.trim());
        team.setCity(city.trim());
        team.setLeague(league);
        return teamRepository.save(team);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        Team team = teamRepository.findById(id).orElse(null);
        if (team == null) {
            return;
        }
        favoriteTeamRepository.deleteAll(favoriteTeamRepository.findAllByTeam_Id(id));
        favoriteTeamRepository.flush();

        for (Player player : team.getPlayers()) {
            player.setTeam(null);
        }
        playerRepository.saveAll(team.getPlayers());
        team.getPlayers().clear();
        playerRepository.flush();
        teamRepository.delete(team);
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
        if (leagueId == null) {
            throw new IllegalArgumentException("League not found");
        }
        return leagueRepository.findById(leagueId)
                .orElseThrow(() -> new IllegalArgumentException("League not found"));
    }
}
