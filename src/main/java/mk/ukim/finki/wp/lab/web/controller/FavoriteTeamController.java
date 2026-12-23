package mk.ukim.finki.wp.lab.web.controller;

import mk.ukim.finki.wp.lab.service.FavoriteTeamService;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import java.security.Principal;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@Controller
@RequestMapping("/favorites")
public class FavoriteTeamController {
    private final FavoriteTeamService favoriteTeamService;

    public FavoriteTeamController(FavoriteTeamService favoriteTeamService) {
        this.favoriteTeamService = favoriteTeamService;
    }

    @PostMapping("/add")
    public String add(@RequestParam(required = false) Long teamId, Principal principal) {
        try {
            favoriteTeamService.add(teamId, principal.getName());
            return "redirect:/favorites";
        } catch (IllegalArgumentException e) {
            return "redirect:/teams?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }

    @GetMapping
    public String favorites(Principal principal, @RequestParam(required = false) String errorMessage, Model model) {
        model.addAttribute("favorites", favoriteTeamService.findAllByUsername(principal.getName()));
        model.addAttribute("errorMessage", errorMessage);
        return "favorites";
    }

    @PostMapping("/{id}/remove")
    public String remove(@PathVariable Long id, Principal principal) {
        try {
            favoriteTeamService.remove(id, principal.getName());
            return "redirect:/favorites";
        } catch (IllegalArgumentException e) {
            return "redirect:/favorites?errorMessage=" + URLEncoder.encode(e.getMessage(), StandardCharsets.UTF_8);
        }
    }
}
