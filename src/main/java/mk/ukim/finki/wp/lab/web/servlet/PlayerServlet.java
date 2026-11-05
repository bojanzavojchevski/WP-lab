
package mk.ukim.finki.wp.lab.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.PlayerService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.support.SpringBeanAutowiringSupport;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.IOException;

@WebServlet("/players")
public class PlayerServlet extends HttpServlet {

    @Autowired
    private PlayerService playerService;

    @Autowired
    private TeamService teamService;

    @Autowired
    private SpringTemplateEngine templateEngine;

    @Override
    public void init() throws ServletException {
        super.init();
        SpringBeanAutowiringSupport.processInjectionBasedOnServletContext(
                this, getServletContext()
        );
    }

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        String teamIdParam = req.getParameter("teamId");

        if (teamIdParam == null || teamIdParam.isBlank()) {
            resp.sendRedirect(req.getContextPath() + "/teams");
            return;
        }

        Team team;

        try {
            Long teamId = Long.parseLong(teamIdParam);
            team = teamService.findById(teamId);
        } catch (IllegalArgumentException e) {
            resp.sendRedirect(req.getContextPath() + "/teams");
            return;
        }

        Context context = new Context();
        context.setVariable("team", team);
        context.setVariable("players", playerService.listPlayers());
        context.setVariable("errorMessage", req.getParameter("errorMessage"));

        resp.setContentType("text/html;charset=UTF-8");
        templateEngine.process("playersList", context, resp.getWriter());
    }
}
