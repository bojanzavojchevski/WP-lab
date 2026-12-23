package mk.ukim.finki.wp.lab.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
public class TeamDetailsController {
    private final TeamService teamService;

    public TeamDetailsController(TeamService teamService) {
        this.teamService = teamService;
    }

    @PostMapping("/teamDetails")
    public String addPlayerToTeam(@RequestParam(required = false) Long teamId,
                                  @RequestParam(required = false) Long playerId, HttpServletRequest request) {
        if (teamId == null) {
            return "redirect:/teams";
        }
        if (!teamService.canEdit(teamId, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
            throw new AccessDeniedException("You cannot add players to this team");
        }
        try {
            teamService.addPlayerToTeam(teamId, playerId);
            return "redirect:/teamDetails?teamId=" + teamId;
        } catch (IllegalArgumentException e) {
            return "redirect:/players?teamId=" + teamId + "&errorMessage="
                    + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }

    @GetMapping("/teamDetails")
    public String getTeamDetailsPage(@RequestParam(required = false) Long teamId, HttpServletRequest request, Model model) {
        if (teamId == null) {
            return "redirect:/teams";
        }
        Team team;
        try {
            team = teamService.findById(teamId);
        } catch (IllegalArgumentException e) {
            return "redirect:/teams";
        }
        model.addAttribute("team", team);
        model.addAttribute("canEdit", (request.isUserInRole("ADMIN") || request.isUserInRole("MANAGER"))
                && teamService.canEdit(teamId, request.getRemoteUser(), request.isUserInRole("ADMIN")));
        return "teamDetails";
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String invalidTeamId() {
        return "redirect:/teams";
    }
}
