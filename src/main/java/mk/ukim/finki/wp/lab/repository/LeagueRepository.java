package mk.ukim.finki.wp.lab.repository;

import mk.ukim.finki.wp.lab.model.League;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LeagueRepository extends JpaRepository<League, Long> {
}
