package mk.ukim.finki.wp.lab.repository;

import mk.ukim.finki.wp.lab.model.FavoriteTeam;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface FavoriteTeamRepository extends JpaRepository<FavoriteTeam, Long> {
    @EntityGraph(attributePaths = {"team", "team.league", "team.players"})
    List<FavoriteTeam> findAllByUsername(String username);

    List<FavoriteTeam> findAllByTeam_Id(Long teamId);

    boolean existsByUsernameAndTeam_Id(String username, Long teamId);

    long countByTeam_Id(Long teamId);
}
