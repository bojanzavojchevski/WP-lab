package mk.ukim.finki.wp.lab.bootstrap;

import jakarta.annotation.PostConstruct;
import mk.ukim.finki.wp.lab.model.League;
import mk.ukim.finki.wp.lab.model.Player;
import mk.ukim.finki.wp.lab.model.Team;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
public class DataHolder
{
    public static List<Team> teams = null;
    public static List<Player> players = null;
    public static List<League> leagues = null;

    @PostConstruct
    public void init()
    {
        teams = new ArrayList<>();
        players = new ArrayList<>();
        leagues = new ArrayList<>();

        leagues.add(new League(1L, "Macedonian First League", "North Macedonia", "First Football League"));
        leagues.add(new League(2L, "Balkan League", "International", "Regional Football League"));

        teams.add(new Team(1L, "Skopje Eagles", "Skopje", new ArrayList<>(), leagues.get(0)));
        teams.add(new Team(2L, "Ohrid Wolves", "Ohrid", new ArrayList<>(), leagues.get(1)));
        teams.add(new Team(3L, "Bitola Lions", "Bitola", new ArrayList<>(), leagues.get(0)));
        teams.add(new Team(4L, "Tetovo Tigers", "Tetovo", new ArrayList<>(), leagues.get(1)));
        teams.add(new Team(5L, "Prilep Falcons", "Prilep", new ArrayList<>(), leagues.get(0)));


        players.add(new Player("P1", "Marko", "Ilievski", "Midfielder", 10));
        players.add(new Player("P2", "Stefan", "Trajkov", "Goalkeeper", 1));
        players.add(new Player("P3", "Ana", "Petreska", "Forward", 9));
        players.add(new Player("P4", "David", "Stojanov", "Defender", 4));
        players.add(new Player("P5", "Filip", "Nikolov", "Midfielder", 8));
        players.add(new Player("P6", "Martin", "Ristovski", "Forward", 10));
        players.add(new Player("P7", "Elena", "Georgieva", "Defender", 5));
        players.add(new Player("P8", "Luka", "Dimitrievski", "Goalkeeper", 1));
        players.add(new Player("P9", "Sara", "Jovanovska", "Midfielder", 7));
        players.add(new Player("P10", "Petar", "Angelov", "Forward", 11));


    }
}
