package mk.ukim.finki.wp.lab;

import mk.ukim.finki.wp.lab.bootstrap.DataHolder;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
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
    @LocalServerPort private int port;

    private Long firstLeague, secondLeague, skopje, ohrid, marko, stefan, martin;
    private final HttpClient http = HttpClient.newBuilder()
            .followRedirects(HttpClient.Redirect.NEVER).build();

    @BeforeEach
    void resetDatabase() {
        // Delete children first to respect foreign keys. This test profile is H2 only.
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

    private HttpResponse<String> get(String path) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .GET().build(), HttpResponse.BodyHandlers.ofString());
    }

    private HttpResponse<String> post(String path, String body) throws Exception {
        return http.send(HttpRequest.newBuilder(URI.create("http://localhost:" + port + path))
                .header("Content-Type", "application/x-www-form-urlencoded")
                .POST(HttpRequest.BodyPublishers.ofString(body)).build(), HttpResponse.BodyHandlers.ofString());
    }

    private void assertRedirect(HttpResponse<String> response, String destination) {
        assertTrue(response.statusCode() >= 300 && response.statusCode() < 400,
                () -> "Expected redirect, got " + response.statusCode() + ": " + response.body());
        assertTrue(response.headers().firstValue("Location").orElse("").contains(destination));
    }
}
