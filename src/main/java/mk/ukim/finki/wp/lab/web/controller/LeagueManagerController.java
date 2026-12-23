package mk.ukim.finki.wp.lab.web.controller;

import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.FavoriteTeamService;
import mk.ukim.finki.wp.lab.service.LeagueService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;

import java.security.Principal;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
@RequestMapping("/my-league")
public class LeagueManagerController {
    private final LeagueService leagueService;
    private final TeamService teamService;
    private final FavoriteTeamService favoriteTeamService;

    public LeagueManagerController(LeagueService leagueService, TeamService teamService,
                                   FavoriteTeamService favoriteTeamService) {
        this.leagueService = leagueService;
        this.teamService = teamService;
        this.favoriteTeamService = favoriteTeamService;
    }

    @GetMapping
    public String myLeague(Principal principal, Model model) {
        String username = principal.getName();
        League league = leagueService.findByManagerUsername(username);
        List<Team> teams = teamService.findAllByManagerUsername(username);

        Map<Long, Long> fanCounts = new HashMap<>();
        for (Team team : teams) {
            fanCounts.put(team.getId(), favoriteTeamService.countByTeamId(team.getId()));
        }
        model.addAttribute("league", league);
        model.addAttribute("teams", teams);
        model.addAttribute("fanCounts", fanCounts);
        return "myLeague";
    }

    @GetMapping("/teams/{id}/fans")
    public String fans(@PathVariable Long id, Principal principal, Model model) {
        if (!teamService.canEdit(id, principal.getName(), false)) {
            throw new AccessDeniedException("You cannot view fans of another league");
        }
        model.addAttribute("team", teamService.findById(id));
        model.addAttribute("fans", favoriteTeamService.findAllByTeamId(id));
        return "fans";
    }
}
