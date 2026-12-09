package mk.ukim.finki.wp.lab.web.controller;

import mk.ukim.finki.wp.lab.service.LeagueService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestParam;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
public class TeamController {
    private final TeamService teamService;
    private final LeagueService leagueService;

    public TeamController(TeamService teamService, LeagueService leagueService) {
        this.teamService = teamService;
        this.leagueService = leagueService;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/teams";
    }

    @GetMapping("/teams")
    public String getTeamsPage(@RequestParam(required = false) String errorMessage,
                               @RequestParam(required = false) Long leagueId, Model model) {
        model.addAttribute("teams", leagueId == null ? teamService.listTeams()
                : teamService.findAllByLeague(leagueId));
        model.addAttribute("leagues", leagueService.listLeagues());
        model.addAttribute("leagueId", leagueId);
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("routePrefix", "");
        return "listTeams";
    }

    @PostMapping("/teams/add")
    public String saveTeam(@RequestParam(required = false) String name,
                           @RequestParam(required = false) String city,
                           @RequestParam(required = false) Long leagueId) {
        try {
            teamService.create(name, city, leagueId);
            return "redirect:/teams";
        } catch (IllegalArgumentException e) {
            return errorRedirect(e.getMessage());
        }
    }

    @PostMapping("/teams/edit/{teamId}")
    public String editTeam(@PathVariable Long teamId,
                           @RequestParam(required = false) String name,
                           @RequestParam(required = false) String city,
                           @RequestParam(required = false) Long leagueId) {
        try {
            teamService.update(teamId, name, city, leagueId);
            return "redirect:/teams";
        } catch (IllegalArgumentException e) {
            return errorRedirect(e.getMessage());
        }
    }

    @PostMapping("/teams/delete/{id}")
    public String deleteTeam(@PathVariable Long id) {
        teamService.deleteById(id);
        return "redirect:/teams";
    }

    @PostMapping("/leagues/delete/{id}")
    public String deleteLeague(@PathVariable Long id) {
        leagueService.deleteById(id);
        return "redirect:/teams";
    }

    @GetMapping("/teams/team-form/{id}")
    public String getEditTeamForm(@PathVariable Long id, Model model) {
        try {
            model.addAttribute("team", teamService.findById(id));
            model.addAttribute("leagues", leagueService.listLeagues());
            return "team-form";
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=TeamNotFound";
        }
    }

    @GetMapping("/teams/team-form")
    public String getAddTeamForm(Model model) {
        model.addAttribute("team", null);
        model.addAttribute("leagues", leagueService.listLeagues());
        return "team-form";
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String invalidId() {
        return errorRedirect("Invalid team or league ID");
    }

    private String errorRedirect(String message) {
        return "redirect:/teams?errorMessage=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
    }
}
