package mk.ukim.finki.wp.lab.web.servlet;

import jakarta.servlet.ServletException;
import jakarta.servlet.annotation.WebServlet;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import mk.ukim.finki.wp.lab.service.TeamService;
import mk.ukim.finki.wp.lab.service.LeagueService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.context.support.SpringBeanAutowiringSupport;
import org.thymeleaf.context.Context;
import org.springframework.security.web.csrf.CsrfToken;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.IOException;

@WebServlet("/servlet/teams")
public class TeamListServlet extends HttpServlet {

    @Autowired
    private TeamService teamService;

    @Autowired
    private LeagueService leagueService;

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

        Long leagueId = null;
        String leagueIdParam = req.getParameter("leagueId");
        try {
            if (leagueIdParam != null && !leagueIdParam.isBlank()) {
                leagueId = Long.valueOf(leagueIdParam);
            }
        } catch (NumberFormatException e) {
            resp.sendRedirect(req.getContextPath() + "/servlet/teams?errorMessage=Invalid+league+ID");
            return;
        }
        Context context = new Context();
        context.setVariable("currentUsername", req.getRemoteUser());
        context.setVariable("csrf", req.getAttribute(CsrfToken.class.getName()));
        context.setVariable("teams", leagueId == null ? teamService.listTeams()
                : teamService.findAllByLeague(leagueId));
        context.setVariable("leagues", leagueService.listLeagues());
        context.setVariable("leagueId", leagueId);
        context.setVariable("routePrefix", "/servlet");
        context.setVariable("errorMessage", req.getParameter("errorMessage"));

        resp.setContentType("text/html;charset=UTF-8");
        templateEngine.process("servlet/listTeams", context, resp.getWriter());
    }
}