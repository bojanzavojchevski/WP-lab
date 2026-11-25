package mk.ukim.finki.wp.lab;

import mk.ukim.finki.wp.lab.bootstrap.DataHolder;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.impl.InMemoryLeagueRepository;
import mk.ukim.finki.wp.lab.repository.impl.InMemoryPlayerRepository;
import mk.ukim.finki.wp.lab.repository.impl.InMemoryTeamRepository;
import mk.ukim.finki.wp.lab.service.impl.PlayerServiceImpl;
import mk.ukim.finki.wp.lab.service.impl.TeamServiceImpl;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class TeamServiceTests {
    private TeamServiceImpl teams;
    private PlayerServiceImpl players;

    @BeforeEach
    void setUp() {
        new DataHolder().init();
        var teamRepository = new InMemoryTeamRepository();
        var playerRepository = new InMemoryPlayerRepository();
        teams = new TeamServiceImpl(teamRepository, playerRepository, new InMemoryLeagueRepository());
        players = new PlayerServiceImpl(playerRepository, teamRepository);
    }

    @Test
    void createTeamWithUniqueIdAndEmptyPlayers() {
        Team created = teams.create("Vardar", "Skopje", 1L);
        Team another = teams.create("Pelister", "Bitola", 2L);
        assertNotEquals(created.getId(), another.getId());
        assertEquals(7, teams.listTeams().size());
        assertEquals(1L, created.getLeague().getId());
        assertTrue(created.getPlayers().isEmpty());
        assertEquals(created, teams.findById(created.getId()));
    }

    @Test
    void editingPreservesPlayersAndId() {
        teams.addPlayerToTeam(2L, "P1");
        Team updated = teams.update(2L, "Ohrid United", "Ohrid", 1L);
        assertEquals(2L, updated.getId());
        assertEquals("Ohrid United", updated.getName());
        assertEquals(1L, updated.getLeague().getId());
        assertEquals("P1", updated.getPlayers().getFirst().getPlayerId());
        assertEquals(5, teams.listTeams().size());
    }

    @Test
    void validationDoesNotChangeStoredTeams() {
        assertThrows(IllegalArgumentException.class, () -> teams.create(" ", "Skopje", 1L));
        assertThrows(IllegalArgumentException.class, () -> teams.create("Vardar", null, 1L));
        assertThrows(IllegalArgumentException.class, () -> teams.create("Vardar", "Skopje", 999L));
        assertThrows(IllegalArgumentException.class, () -> teams.update(999L, "Vardar", "Skopje", 1L));
        assertThrows(IllegalArgumentException.class, () -> teams.update(2L, "New name", "Ohrid", 999L));
        assertEquals("Ohrid Wolves", teams.findById(2L).getName());
        assertEquals(5, teams.listTeams().size());
    }

    @Test
    void playerAndJerseyConflictsAreRejected() {
        teams.addPlayerToTeam(2L, "P1");
        assertEquals("Player already plays for Ohrid Wolves", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(1L, "P1")).getMessage());
        assertEquals("Jersey number 10 is already taken in this team", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(2L, "P6")).getMessage());
        assertEquals("Player not selected", assertThrows(IllegalArgumentException.class,
                () -> teams.addPlayerToTeam(2L, null)).getMessage());
        teams.addPlayerToTeam(1L, "P6");
        assertEquals(1, teams.findById(2L).getPlayers().size());
    }

    @Test
    void deletingTeamReleasesPlayersWithoutDeletingThem() {
        teams.addPlayerToTeam(2L, "P1");
        teams.addPlayerToTeam(2L, "P2");
        assertEquals(8, players.listAvailablePlayers().size());
        teams.deleteById(2L);
        assertEquals(4, teams.listTeams().size());
        assertThrows(IllegalArgumentException.class, () -> teams.findById(2L));
        assertEquals(10, players.listAvailablePlayers().size());
        assertEquals(10, players.listPlayers().size());
        assertEquals(1, teams.addPlayerToTeam(1L, "P1").getPlayers().size());
    }
}
