package mk.ukim.finki.wp.lab;

import mk.ukim.finki.wp.lab.bootstrap.DataHolder;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.repository.FavoriteTeamRepository;
import mk.ukim.finki.wp.lab.service.FavoriteTeamService;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.service.LeagueService;
import mk.ukim.finki.wp.lab.service.PlayerService;
import mk.ukim.finki.wp.lab.service.TeamService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.test.context.ActiveProfiles;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

import static org.junit.jupiter.api.Assertions.*;

// Use real H2 transactions (no enclosing test transaction), including real HTTP
// requests so both DispatcherServlet and legacy servlet routes are exercised.
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
@ActiveProfiles("dev")
class TeamServiceTests {
    @Autowired private TeamService teams;
    @Autowired private PlayerService players;
    @Autowired private LeagueService leagues;
    @Autowired private TeamRepository teamRepository;
    @Autowired private PlayerRepository playerRepository;
    @Autowired private LeagueRepository leagueRepository;
    @Autowired private DataHolder dataHolder;
    @Autowired private FavoriteTeamRepository favoriteRepository;
    @Autowired private FavoriteTeamService favorites;
    @LocalServerPort private int port;

    private Long firstLeague, secondLeague, skopje, ohrid, marko, stefan, martin;
    private Browser browser;

    @BeforeEach
    void resetDatabase() {
        // Delete children first to respect foreign keys. This test profile is H2 only.
        browser = new Browser();
        favoriteRepository.deleteAllInBatch();
        playerRepository.deleteAllInBatch();
        teamRepository.deleteAllInBatch();
        leagueRepository.deleteAllInBatch();
        dataHolder.init();
        firstLeague = leagueId("Macedonian First League");
        secondLeague = leagueId("Balkan League");
        skopje = teamId("Skopje Eagles");
        ohrid = teamId("Ohrid Wolves");
        marko = playerId("Marko");
        stefan = playerId("Stefan");
        martin = playerId("Martin");
    }

    private Long leagueId(String name) {
        return leagues.listLeagues().stream().filter(l -> l.getName().equals(name))
                .findFirst().orElseThrow().getId();
    }

    private Long teamId(String name) {
        return teams.listTeams().stream().filter(t -> t.getName().equals(name))
                .findFirst().orElseThrow().getId();
    }

    private Long playerId(String name) {
        return players.listPlayers().stream().filter(p -> p.getFirstName().equals(name))
                .findFirst().orElseThrow().getPlayerId();
    }

    @Test
    void seedIsIdempotent() {
        dataHolder.init();
        assertEquals(3, leagueRepository.count());
        assertEquals(5, teamRepository.count());
        assertEquals(10, playerRepository.count());
        assertEquals(10, players.listAvailablePlayers().size());
        assertTrue(teams.listTeams().stream().allMatch(t -> t.getPlayers().isEmpty()));
    }

    @Test
    void createAndEditPersistAndPreservePlayers() {
        Team created = teams.create("Vardar", "Skopje", firstLeague);
        Team another = teams.create("Pelister", "Bitola", secondLeague);
        assertNotNull(created.getId());
        assertNotEquals(created.getId(), another.getId());
        assertTrue(created.getPlayers().isEmpty());
        teams.addPlayerToTeam(created.getId(), marko);
        teams.update(created.getId(), "FC Vardar", "Ohrid", secondLeague);
        Team stored = teams.findById(created.getId());
        assertEquals("FC Vardar", stored.getName());
        assertEquals("Ohrid", stored.getCity());
        assertEquals(secondLeague, stored.getLeague().getId());
        assertEquals(marko, stored.getPlayers().getFirst().getPlayerId());
        assertEquals(created.getId(), players.findByPlayerId(marko).getTeam().getId());
        assertEquals(7, teamRepository.count());
        assertTrue(teams.findAllByLeague(secondLeague).stream()
                .anyMatch(t -> t.getId().equals(created.getId())));
        assertFalse(teams.findAllByLeague(firstLeague).stream()
                .anyMatch(t -> t.getId().equals(created.getId())));
    }

    @Test
    void validationDoesNotChangeStoredTeams() {
        assertEquals("Team name is required", assertThrows(IllegalArgumentException.class,
                () -> teams.create(" ", "Skopje", firstLeague)).getMessage());
        assertEquals("City is required", assertThrows(IllegalArgumentException.class,
                () -> teams.create("Vardar", null, firstLeague)).getMessage());
        assertEquals("League not found", assertThrows(IllegalArgumentException.class,
                () -> teams.create("Vardar", "Skopje", null)).getMessage());
        assertThrows(IllegalArgumentException.class,
                () -> teams.update(ohrid, "New name", "Ohrid", Long.MAX_VALUE));
        assertEquals("Ohrid Wolves", teams.findById(ohrid).getName());
        assertEquals(5, teamRepository.count());
    }

    @Test
    void playerAndJerseyConflictsAreRejected() {
        teams.addPlayerToTeam(ohrid, marko);
        assertEquals("Player already plays for Ohrid Wolves", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(skopje, marko)).getMessage());
        assertEquals("Jersey number 10 is already taken in this team", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(ohrid, martin)).getMessage());
        assertEquals("Player not selected", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(ohrid, null)).getMessage());
        assertEquals("Player not found", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(ohrid, Long.MAX_VALUE)).getMessage());
        teams.addPlayerToTeam(skopje, martin);
        assertEquals(1, teams.findById(ohrid).getPlayers().size());
    }

    @Test
    void deletingTeamReleasesPlayersWithoutDeletingThem() {
        teams.addPlayerToTeam(ohrid, marko);
        teams.addPlayerToTeam(ohrid, stefan);
        assertEquals(8, players.listAvailablePlayers().size());
        teams.deleteById(ohrid);
        assertEquals(4, teamRepository.count());
        assertFalse(teamRepository.existsById(ohrid));
        assertEquals(10, playerRepository.count());
        assertNull(players.findByPlayerId(marko).getTeam());
        assertNull(players.findByPlayerId(stefan).getTeam());
        assertEquals(10, players.listAvailablePlayers().size());
        teams.addPlayerToTeam(skopje, marko);
        assertEquals(skopje, players.findByPlayerId(marko).getTeam().getId());
    }

    @Test
    void deletingLeagueAlsoDeletesItsTeamsAndReleasesTheirPlayers() {
        teams.addPlayerToTeam(ohrid, marko);
        leagues.deleteById(secondLeague);
        assertFalse(leagueRepository.existsById(secondLeague));
        assertFalse(teamRepository.existsById(ohrid));
        assertTrue(teams.findAllByLeague(secondLeague).isEmpty());
        assertEquals(3, teamRepository.count());
        assertEquals(10, playerRepository.count());
        assertNull(players.findByPlayerId(marko).getTeam());
        teams.addPlayerToTeam(skopje, marko);
        assertEquals(skopje, players.findByPlayerId(marko).getTeam().getId());
    }

    @Test
    void mvcFilteringAndPostRedirectGet() throws Exception {
        assertRedirect(get("/"), "/teams");
        var all = get("/teams");
        assertEquals(200, all.statusCode());
        assertTrue(all.body().contains("Skopje Eagles"));
        var filtered = get("/teams?leagueId=" + secondLeague);
        assertEquals(200, filtered.statusCode());
        assertTrue(filtered.body().contains("Ohrid Wolves"));
        assertFalse(filtered.body().contains("Skopje Eagles"));
        browser.login("admin", "admin", "/teams");
        assertRedirect(get("/teams/team-form/" + Long.MAX_VALUE), "errorMessage=TeamNotFound");
        assertRedirect(post("/teams/add", "name=Vardar&city=Skopje&leagueId=" + firstLeague), "/teams");
        assertTrue(get("/teams").body().contains("Vardar"));
        assertEquals(200, get("/players?teamId=" + ohrid).statusCode());
        assertRedirect(post("/teamDetails", "teamId=" + ohrid + "&playerId=" + marko),
                "/teamDetails?teamId=" + ohrid);
        for (int i = 0; i < 2; i++) {
            var details = get("/teamDetails?teamId=" + ohrid);
            assertEquals(200, details.statusCode());
            assertTrue(details.body().contains("Marko Ilievski"));
        }
        assertEquals(1, teams.findById(ohrid).getPlayers().size());
        assertRedirect(post("/teamDetails", "teamId=" + ohrid), "errorMessage=");
    }

    @Test
    void legacyServletRoutesStillWork() throws Exception {
        assertRedirect(get("/servlet/teams"), "/login");
        browser.login("admin", "admin", "/teams");
        assertEquals(200, get("/servlet/teams").statusCode());
        assertEquals(200, get("/servlet/players?teamId=" + ohrid).statusCode());
        assertRedirect(post("/servlet/teamDetails", "teamId=" + ohrid + "&playerId=" + marko),
                "/servlet/teamDetails?teamId=" + ohrid);
        var details = get("/servlet/teamDetails?teamId=" + ohrid);
        assertEquals(200, details.statusCode());
        assertTrue(details.body().contains("Marko Ilievski"));
        assertEquals(ohrid, players.findByPlayerId(marko).getTeam().getId());
        assertRedirect(post("/servlet/teamDetails", "teamId=" + ohrid), "errorMessage=");
    }

    @Test
    void existingLeagueGetsManagerWithoutWipingData() {
        var league = leagueRepository.findById(firstLeague).orElseThrow();
        league.setManagerUsername(null);
        leagueRepository.save(league);
        teams.addPlayerToTeam(skopje, marko);
        dataHolder.init();
        assertEquals("bojan.zavojchevski", leagueRepository.findById(firstLeague).orElseThrow().getManagerUsername());
        assertEquals(1, teams.findById(skopje).getPlayers().size());
        assertEquals(3, leagueRepository.count());
    }

    @Test
    void existingDemoManagerUsernamesAreUpgradedWithoutWipingData() {
        var first = leagueRepository.findById(firstLeague).orElseThrow();
        var second = leagueRepository.findById(secondLeague).orElseThrow();
        var third = leagueRepository.findById(leagueId("European League")).orElseThrow();
        first.setManagerUsername("marko.petrov");
        second.setManagerUsername("ana.stojanova");
        third.setManagerUsername("stefan.nikolov");
        leagueRepository.saveAll(java.util.List.of(first, second, third));
        teams.addPlayerToTeam(skopje, marko);

        dataHolder.init();
        dataHolder.init();

        assertEquals("bojan.zavojchevski", leagueRepository.findById(firstLeague).orElseThrow().getManagerUsername());
        assertEquals("marija.cvetanova", leagueRepository.findById(secondLeague).orElseThrow().getManagerUsername());
        assertEquals("stanko.dzeparoski", leagueRepository.findById(third.getId()).orElseThrow().getManagerUsername());
        assertEquals(1, teams.findById(skopje).getPlayers().size());
        assertEquals(3, leagueRepository.count());
        assertEquals(5, teamRepository.count());
    }

    @Test
    void anonymousAndUserAccessRulesAndCsrf() throws Exception {
        var publicPage = get("/teams");
        assertEquals(200, publicPage.statusCode());
        assertFalse(publicPage.body().contains("Add new team"));
        assertFalse(publicPage.body().contains("selectTeamForm"));
        assertEquals(200, get("/teamDetails?teamId=" + skopje).statusCode());
        assertRedirect(get("/players?teamId=" + skopje), "/login");
        assertRedirect(get("/favorites"), "/login");

        browser.login("user1", "user1", "/teams");
        var page = get("/teams");
        assertTrue(page.body().contains("user1"));
        assertTrue(page.body().contains("/favorites/add"));
        assertFalse(page.body().contains("selectTeamForm"));
        assertFalse(page.body().contains("/teams/delete/"));
        assertFalse(page.body().contains("/teams/team-form"));
        assertFalse(get("/teamDetails?teamId=" + skopje).body().contains("Add another player"));
        assertDenied(get("/teams/team-form/" + skopje));
        assertDenied(get("/teams/team-form"));
        assertDenied(get("/players?teamId=" + skopje));
        assertDenied(get("/my-league"));
        assertDenied(get("/h2/"));
        assertDenied(get("/servlet/teams"));
        assertDenied(post("/teams/add", "name=Bad&city=Bad&leagueId=" + firstLeague));
        assertDenied(post("/teams/delete/" + skopje, ""));
        assertDenied(post("/leagues/delete/" + firstLeague, ""));
        assertDenied(post("/teamDetails", "teamId=" + skopje + "&playerId=" + marko));
        assertDenied(browser.rawPost("/favorites/add", "teamId=" + skopje));
        assertEquals(0, favoriteRepository.count());
    }

    @Test
    void favoritesArePrivateAndManagersCanSeeOnlyTheirOwnFans() throws Exception {
        browser.login("user1", "user1", "/teams");
        assertRedirect(post("/favorites/add", "teamId=" + skopje + "&username=user2"), "/favorites");
        assertEquals(1, favorites.findAllByUsername("user1").size());
        assertTrue(favorites.findAllByUsername("user2").isEmpty());
        assertRedirect(post("/favorites/add", "teamId=" + skopje), "Team+already+in+favorites");
        var list = get("/favorites");
        assertEquals(200, list.statusCode());
        assertTrue(list.body().contains("Skopje Eagles"));
        assertTrue(list.body().contains("name=\"_csrf\""));
        Long favoriteId = favorites.findAllByUsername("user1").getFirst().getId();

        Browser other = new Browser();
        other.login("user2", "user2", "/teams");
        assertFalse(other.get("/favorites").body().contains("Skopje Eagles"));
        assertDenied(other.post("/favorites/" + favoriteId + "/remove", ""));
        assertRedirect(other.post("/favorites/add", "teamId=" + skopje), "/favorites");
        assertEquals(2, favorites.countByTeamId(skopje));

        Browser manager = new Browser();
        manager.login("bojan.zavojchevski", "manager1", "/my-league");
        var dashboard = manager.get("/my-league");
        assertEquals(200, dashboard.statusCode());
        assertTrue(dashboard.body().contains("Skopje Eagles"));
        assertFalse(dashboard.body().contains("Ohrid Wolves"));
        assertTrue(dashboard.body().contains(">2</td>"));
        var fans = manager.get("/my-league/teams/" + skopje + "/fans");
        assertEquals(200, fans.statusCode());
        assertTrue(fans.body().contains("user1"));
        assertTrue(fans.body().contains("user2"));
        assertDenied(manager.get("/my-league/teams/" + ohrid + "/fans"));
        assertDenied(manager.get("/favorites"));
        assertRedirect(post("/favorites/" + favoriteId + "/remove", ""), "/favorites");
        assertEquals(1, favorites.countByTeamId(skopje));
    }

    @Test
    void managersCannotModifyOtherLeaguesOrTransferTeams() throws Exception {
        browser.login("bojan.zavojchevski", "manager1", "/my-league");
        assertEquals(200, get("/teams").statusCode());
        assertTrue(get("/teams").body().contains("/teams/team-form/" + skopje));
        assertFalse(get("/teams").body().contains("/teams/team-form/" + ohrid));
        assertDenied(get("/teams/team-form/" + ohrid));
        assertDenied(post("/teams/edit/" + ohrid, "name=Changed&city=Ohrid&leagueId=" + firstLeague));
        assertDenied(get("/players?teamId=" + ohrid));
        assertDenied(post("/teamDetails", "teamId=" + ohrid + "&playerId=" + marko));
        assertDenied(post("/teams/delete/" + skopje, ""));
        assertDenied(post("/leagues/delete/" + firstLeague, ""));
        assertDenied(post("/favorites/add", "teamId=" + skopje));
        assertDenied(get("/servlet/teams"));

        var form = get("/teams/team-form");
        assertEquals(200, form.statusCode());
        assertTrue(form.body().contains("Macedonian First League"));
        assertFalse(form.body().contains("Balkan League"));
        assertRedirect(post("/teams/add", "name=NewTeam&city=Skopje&leagueId=" + secondLeague), "/teams");
        assertEquals(firstLeague, teams.findById(teamId("NewTeam")).getLeague().getId());
        assertEquals(200, get("/teams/team-form/" + skopje).statusCode());
        assertRedirect(post("/teams/edit/" + skopje, "name=Edited&city=Skopje&leagueId=" + secondLeague), "/teams");
        assertEquals(firstLeague, teams.findById(skopje).getLeague().getId());
        assertEquals(200, get("/players?teamId=" + skopje).statusCode());
        assertRedirect(post("/teamDetails", "teamId=" + skopje + "&playerId=" + marko), "/teamDetails?teamId=");
        assertEquals(skopje, players.findByPlayerId(marko).getTeam().getId());
        assertEquals("Ohrid Wolves", teams.findById(ohrid).getName());
    }

    @Test
    void adminCanDeleteTeamsAndLeaguesWithFavoritesAndPlayers() throws Exception {
        favorites.add(ohrid, "user1");
        favorites.add(ohrid, "user2");
        favorites.add(skopje, "user2");
        teams.addPlayerToTeam(ohrid, marko);
        browser.login("admin", "admin", "/teams");
        assertDenied(get("/favorites"));
        assertDenied(get("/my-league"));
        assertEquals(200, get("/h2/").statusCode());
        assertEquals(200, get("/teams/team-form/" + ohrid).statusCode());
        assertDenied(browser.rawPost("/teams/delete/" + ohrid, ""));
        assertTrue(teamRepository.existsById(ohrid));
        assertRedirect(post("/teams/delete/" + ohrid, ""), "/teams");
        assertFalse(teamRepository.existsById(ohrid));
        assertEquals(0, favorites.countByTeamId(ohrid));
        assertNull(players.findByPlayerId(marko).getTeam());
        assertRedirect(post("/leagues/delete/" + firstLeague, ""), "/teams");
        assertFalse(teamRepository.existsById(skopje));
        assertEquals(0, favoriteRepository.count());
    }

    @Test
    void allLoginsAndPostLogout() throws Exception {
        String token = browser.csrfFrom(get("/login"));
        assertRedirect(browser.rawPost("/login", "username=admin&password=wrong&_csrf=" + token), "/login?error");
        assertEquals(200, get("/login?error").statusCode());
        browser.login("admin", "admin", "/teams");
        assertDenied(browser.rawPost("/logout", ""));
        assertRedirect(post("/logout", ""), "/login?logout");
        assertRedirect(get("/teams/team-form"), "/login");
        for (String[] account : new String[][] {
                {"marija.cvetanova", "manager2"}, {"stanko.dzeparoski", "manager3"}}) {
            Browser manager = new Browser();
            manager.login(account[0], account[1], "/my-league");
            assertEquals(200, manager.get("/my-league").statusCode());
        }
    }

    private void assertDenied(HttpResponse<String> response) {
        assertEquals(403, response.statusCode(), () -> response.body());
        assertTrue(response.body().contains("Access denied"), () -> response.body());
    }

    private class Browser {
        private final HttpClient http = HttpClient.newBuilder()
                .cookieHandler(new CookieManager(null, CookiePolicy.ACCEPT_ALL))
                .followRedirects(HttpClient.Redirect.NEVER).build();
        private String csrf;

        HttpResponse<String> get(String path) throws Exception {
            return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .GET().build(), HttpResponse.BodyHandlers.ofString());
        }

        String csrfFrom(HttpResponse<String> response) {
            Matcher matcher = Pattern.compile("name=\"_csrf\"\\s+value=\"([^\"]+)\"").matcher(response.body());
            assertTrue(matcher.find(), () -> "Missing CSRF field: " + response.body());
            return URLEncoder.encode(matcher.group(1), StandardCharsets.UTF_8);
        }

        void login(String username, String password, String destination) throws Exception {
            csrf = csrfFrom(get("/login"));
            assertRedirect(post("/login", "username=" + username + "&password=" + password), destination);
            csrf = csrfFrom(get("/teams"));
        }

        HttpResponse<String> post(String path, String body) throws Exception {
            return rawPost(path, body + (body.isEmpty() ? "" : "&") + "_csrf=" + csrf);
        }

        HttpResponse<String> rawPost(String path, String body) throws Exception {
            return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                    .header("Content-Type", "application/x-www-form-urlencoded")
                    .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
        }
    }

    private HttpResponse<String> get(String path) throws Exception {
        return browser.get(path);
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return browser.post(path, body);
    }

    private void assertRedirect(HttpResponse<String> response, String destination) {
        assertTrue(response.statusCode() >= 300 && response.statusCode() < 400,
                () -> "Expected redirect, got " + response.statusCode() + ": " + response.body());
        assertTrue(response.headers().firstValue("Location").orElse("").contains(destination));
    }
}
