
package mk.ukim.finki.wp.lab.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.support.SpringBeanAutowiringSupport;
import org.thymeleaf.context.Context;
import org.springframework.security.web.csrf.CsrfToken;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.IOException;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

@WebServlet("/servlet/teamDetails")
public class TeamDetailsServlet extends HttpServlet {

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
    protected void doPost(HttpServletRequest req,
                          HttpServletResponse resp)
            throws ServletException, IOException {

        String teamIdParam = req.getParameter("teamId");
        String playerIdParam = req.getParameter("playerId");

        Long teamId;

        try {
            teamId = Long.parseLong(teamIdParam);
        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/servlet/teams");
            return;
        }

        try {
            Long playerId = playerIdParam == null || playerIdParam.isBlank()
                    ? null : Long.valueOf(playerIdParam);
            teamService.addPlayerToTeam(teamId, playerId);

            resp.sendRedirect(req.getContextPath()
                    + "/servlet/teamDetails?teamId=" + teamId);

        } catch (IllegalArgumentException e) {

            String errorMessage = URLEncoder.encode(
                    e.getMessage(),
                    StandardCharsets.UTF_8
            );

            resp.sendRedirect(req.getContextPath()
                    + "/servlet/players?teamId=" + teamId
                    + "&errorMessage=" + errorMessage);
        }
    }

    @Override
    protected void doGet(HttpServletRequest req,
                         HttpServletResponse resp)
            throws ServletException, IOException {

        String teamIdParam = req.getParameter("teamId");

        if (teamIdParam == null || teamIdParam.isBlank()) {
            resp.sendRedirect(req.getContextPath() + "/servlet/teams");
            return;
        }

        Team team;

        try {
            Long teamId = Long.parseLong(teamIdParam);
            team = teamService.findById(teamId);
        } catch (IllegalArgumentException e) {
            resp.sendRedirect(req.getContextPath() + "/servlet/teams");
            return;
        }

        Context context = new Context();
        context.setVariable("currentUsername", req.getRemoteUser());
        context.setVariable("csrf", req.getAttribute(CsrfToken.class.getName()));
        context.setVariable("team", team);
        context.setVariable("routePrefix", "/servlet");

        resp.setContentType("text/html;charset=UTF-8");
        templateEngine.process("servlet/teamDetails", context, resp.getWriter());
    }
}
