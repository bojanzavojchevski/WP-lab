package mk.ukim.finki.wp.lab.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.service.LeagueService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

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
                               @RequestParam(required = false) Long leagueId,
                               HttpServletRequest request, Model model) {
        model.addAttribute("teams", leagueId == null ? teamService.listTeams()
                : teamService.findAllByLeague(leagueId));
        model.addAttribute("leagues", leagueService.listLeagues());
        model.addAttribute("leagueId", leagueId);
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("currentUsername", request.getRemoteUser());
        return "listTeams";
    }

    @PostMapping("/teams/add")
    public String saveTeam(@RequestParam(required = false) String name,
                           @RequestParam(required = false) String city,
                           @RequestParam(required = false) Long leagueId,
                           HttpServletRequest request) {
        try {
            teamService.create(name, city, resolveLeagueId(leagueId, request));
            return "redirect:/teams";
        } catch (IllegalArgumentException e) {
            return errorRedirect(e.getMessage());
        }
    }

    @PostMapping("/teams/edit/{teamId}")
    public String editTeam(@PathVariable Long teamId,
                           @RequestParam(required = false) String name,
                           @RequestParam(required = false) String city,
                           @RequestParam(required = false) Long leagueId,
                           HttpServletRequest request) {
        checkCanEdit(teamId, request);
        try {
            teamService.update(teamId, name, city, resolveLeagueId(leagueId, request));
            return "redirect:/teams";
        } catch (IllegalArgumentException e) {
            return errorRedirect(e.getMessage());
        }
    }

    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/teams/delete/{id}")
    public String deleteTeam(@PathVariable Long id) {
        teamService.deleteById(id);
        return "redirect:/teams";
    }

    // The extra Lab 2 league-deletion feature must also be ADMIN-only.
    @PreAuthorize("hasRole('ADMIN')")
    @PostMapping("/leagues/delete/{id}")
    public String deleteLeague(@PathVariable Long id) {
        leagueService.deleteById(id);
        return "redirect:/teams";
    }

    @GetMapping("/teams/team-form/{id}")
    public String getEditTeamForm(@PathVariable Long id, HttpServletRequest request, Model model) {
        checkCanEdit(id, request);
        try {
            model.addAttribute("team", teamService.findById(id));
            model.addAttribute("leagues", allowedLeagues(request));
            return "team-form";
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=TeamNotFound";
        }
    }

    @GetMapping("/teams/team-form")
    public String getAddTeamForm(HttpServletRequest request, Model model) {
        model.addAttribute("team", null);
        model.addAttribute("leagues", allowedLeagues(request));
        return "team-form";
    }

    private void checkCanEdit(Long teamId, HttpServletRequest request) {
        if (!teamService.canEdit(teamId, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
            throw new AccessDeniedException("You cannot edit this team");
        }
    }

    private List<League> allowedLeagues(HttpServletRequest request) {
        return request.isUserInRole("ADMIN") ? leagueService.listLeagues()
                : List.of(leagueService.findByManagerUsername(request.getRemoteUser()));
    }

    private Long resolveLeagueId(Long leagueId, HttpServletRequest request) {
        return request.isUserInRole("ADMIN") ? leagueId
                : leagueService.findByManagerUsername(request.getRemoteUser()).getId();
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String invalidId() {
        return errorRedirect("Invalid team or league ID");
    }

    private String errorRedirect(String message) {
        return "redirect:/teams?errorMessage=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
    }
}
