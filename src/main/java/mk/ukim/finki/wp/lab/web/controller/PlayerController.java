package mk.ukim.finki.wp.lab.web.controller;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.security.access.AccessDeniedException;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.PlayerService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

@Controller
public class PlayerController {
    private final PlayerService playerService;
    private final TeamService teamService;

    public PlayerController(PlayerService playerService, TeamService teamService) {
        this.playerService = playerService;
        this.teamService = teamService;
    }

    @GetMapping("/players")
    public String getPlayersPage(@RequestParam(required = false) Long teamId,
                                 @RequestParam(required = false) String errorMessage,
                                 @RequestParam(defaultValue = "false") boolean availableOnly,
                                 HttpServletRequest request, Model model) {
        if (teamId == null) {
            return "redirect:/teams";
        }
        if (!teamService.canEdit(teamId, request.getRemoteUser(), request.isUserInRole("ADMIN"))) {
            throw new AccessDeniedException("You cannot add players to this team");
        }
        Team team;
        try {
            team = teamService.findById(teamId);
        } catch (IllegalArgumentException e) {
            return "redirect:/teams";
        }
        model.addAttribute("team", team);
        model.addAttribute("players", availableOnly ? playerService.listAvailablePlayers() : playerService.listPlayers());
        model.addAttribute("availableOnly", availableOnly);
        model.addAttribute("errorMessage", errorMessage);
        model.addAttribute("routePrefix", "");
        return "playersList";
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public String invalidTeamId() {
        return "redirect:/teams";
    }
}
