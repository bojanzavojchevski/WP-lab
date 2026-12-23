package mk.ukim.finki.wp.lab.service;

import mk.ukim.finki.wp.lab.model.FavoriteTeam;
import java.util.List;

public interface FavoriteTeamService {
    FavoriteTeam add(Long teamId, String username);
    List<FavoriteTeam> findAllByUsername(String username);
    void remove(Long favoriteId, String username);
    List<FavoriteTeam> findAllByTeamId(Long teamId);
    long countByTeamId(Long teamId);
}
