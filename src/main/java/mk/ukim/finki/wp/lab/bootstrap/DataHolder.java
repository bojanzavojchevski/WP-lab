package mk.ukim.finki.wp.lab.bootstrap;

import jakarta.annotation.PostConstruct;
import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.LeagueRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.repository.PlayerRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import java.util.List;

@Component
public class DataHolder {
    private final LeagueRepository leagueRepository;
    private final TeamRepository teamRepository;
    private final PlayerRepository playerRepository;

    public DataHolder(LeagueRepository leagueRepository, TeamRepository teamRepository,
                      PlayerRepository playerRepository) {
        this.leagueRepository = leagueRepository;
        this.teamRepository = teamRepository;
        this.playerRepository = playerRepository;
    }

    @PostConstruct
    public void init() {
        if (leagueRepository.count() == 0) {
            leagueRepository.saveAll(List.of(
                    new League("Macedonian First League", "North Macedonia", "First Football League"),
                    new League("Balkan League", "International", "Regional Football League"),
                    new League("European League", "International", "European Football League")
            ));
        }

        // Initialize missing managers and upgrade the previous Lab 4 demo usernames.
        // Keep all existing teams, players, favorites and custom league assignments.
        for (League league : leagueRepository.findAll()) {
            String manager = switch (league.getName()) {
                case "Macedonian First League" -> "bojan.zavojchevski";
                case "Balkan League" -> "marija.cvetanova";
                case "European League" -> "stanko.dzeparoski";
                default -> null;
            };
            String oldManager = switch (league.getName()) {
                case "Macedonian First League" -> "marko.petrov";
                case "Balkan League" -> "ana.stojanova";
                case "European League" -> "stefan.nikolov";
                default -> null;
            };
            String current = league.getManagerUsername();
            if (manager != null && (current == null || current.isBlank() || current.equals(oldManager))
                    && leagueRepository.findByManagerUsername(manager).isEmpty()) {
                league.setManagerUsername(manager);
                leagueRepository.save(league);
            }
        }

        if (teamRepository.count() == 0) {
            List<League> leagues = leagueRepository.findAll(Sort.by("id"));
            League first = leagues.stream().filter(l -> l.getName().equals("Macedonian First League"))
                    .findFirst().orElse(leagues.getFirst());
            League second = leagues.stream().filter(l -> l.getName().equals("Balkan League"))
                    .findFirst().orElse(leagues.size() > 1 ? leagues.get(1) : first);
            teamRepository.saveAll(List.of(
                    new Team("Skopje Eagles", "Skopje", first),
                    new Team("Ohrid Wolves", "Ohrid", second),
                    new Team("Bitola Lions", "Bitola", first),
                    new Team("Tetovo Tigers", "Tetovo", second),
                    new Team("Prilep Falcons", "Prilep", first)
            ));
        }

        if (playerRepository.count() == 0) {
            playerRepository.saveAll(List.of(
                    new Player("Marko", "Ilievski", "Midfielder", 10),
                    new Player("Stefan", "Trajkov", "Goalkeeper", 1),
                    new Player("Ana", "Petreska", "Forward", 9),
                    new Player("David", "Stojanov", "Defender", 4),
                    new Player("Filip", "Nikolov", "Midfielder", 8),
                    new Player("Martin", "Ristovski", "Forward", 10),
                    new Player("Elena", "Georgieva", "Defender", 5),
                    new Player("Luka", "Dimitrievski", "Goalkeeper", 1),
                    new Player("Sara", "Jovanovska", "Midfielder", 7),
                    new Player("Petar", "Angelov", "Forward", 11)
            ));
        }
    }
}
