package mk.ukim.finki.wp.lab.repository;

import mk.ukim.finki.wp.lab.model.Team;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import java.util.List;
import java.util.Optional;

public interface TeamRepository extends JpaRepository<Team, Long> {
    @Override
    @EntityGraph(attributePaths = {"league", "players"})
    List<Team> findAll();

    @Override
    @EntityGraph(attributePaths = {"league", "players"})
    Optional<Team> findById(Long id);

    @EntityGraph(attributePaths = {"league", "players"})
    List<Team> findAllByLeague_Id(Long leagueId);

    @EntityGraph(attributePaths = {"league", "players"})
    List<Team> findAllByLeague_ManagerUsername(String managerUsername);
}
