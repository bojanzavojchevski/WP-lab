package mk.ukim.finki.wp.lab.service.impl;

import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.service.LeagueService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
public class LeagueServiceImpl implements LeagueService {
    private final LeagueRepository leagueRepository;
    private final TeamService teamService;

    public LeagueServiceImpl(LeagueRepository leagueRepository, TeamService teamService) {
        this.leagueRepository = leagueRepository;
        this.teamService = teamService;
    }

    @Override
    public List<League> listLeagues() {
        return leagueRepository.findAll();
    }

    @Override
    public League findByManagerUsername(String username) {
        return leagueRepository.findByManagerUsername(username)
                .orElseThrow(() -> new org.springframework.security.access.AccessDeniedException("No league assigned"));
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        if (!leagueRepository.existsById(id)) {
            return;
        }

        for (Team team : teamService.findAllByLeague(id)) {
            teamService.deleteById(team.getId());
        }
        leagueRepository.flush();
        leagueRepository.deleteById(id);
    }
}
