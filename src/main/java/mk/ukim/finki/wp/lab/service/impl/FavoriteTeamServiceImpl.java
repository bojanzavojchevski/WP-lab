package mk.ukim.finki.wp.lab.service.impl;

import mk.ukim.finki.wp.lab.model.FavoriteTeam;
import mk.ukim.finki.wp.lab.model.Team;
import mk.ukim.finki.wp.lab.repository.FavoriteTeamRepository;
import mk.ukim.finki.wp.lab.repository.TeamRepository;
import mk.ukim.finki.wp.lab.service.FavoriteTeamService;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class FavoriteTeamServiceImpl implements FavoriteTeamService {
    private final FavoriteTeamRepository favoriteTeamRepository;
    private final TeamRepository teamRepository;

    public FavoriteTeamServiceImpl(FavoriteTeamRepository favoriteTeamRepository,
                                   TeamRepository teamRepository) {
        this.favoriteTeamRepository = favoriteTeamRepository;
        this.teamRepository = teamRepository;
    }

    @Override
    @Transactional
    public FavoriteTeam add(Long teamId, String username) {
        if (teamId == null) {
            throw new IllegalArgumentException("Team not found");
        }
        Team team = teamRepository.findById(teamId)
                .orElseThrow(() -> new IllegalArgumentException("Team not found"));
        if (favoriteTeamRepository.existsByUsernameAndTeam_Id(username, teamId)) {
            throw new IllegalArgumentException("Team already in favorites");
        }
        try {
            return favoriteTeamRepository.saveAndFlush(new FavoriteTeam(username, team));
        } catch (DataIntegrityViolationException e) {
            // The database constraint also protects against simultaneous duplicate requests.
            throw new IllegalArgumentException("Unable to add favorite (duplicate or team no longer exists)", e);
        }
    }

    @Override
    public List<FavoriteTeam> findAllByUsername(String username) {
        return favoriteTeamRepository.findAllByUsername(username);
    }

    @Override
    @Transactional
    public void remove(Long favoriteId, String username) {
        FavoriteTeam favorite = favoriteTeamRepository.findById(favoriteId)
                .orElseThrow(() -> new IllegalArgumentException("Favorite not found"));
        if (!favorite.getUsername().equals(username)) {
            throw new AccessDeniedException("You cannot remove another user's favorite");
        }
        favoriteTeamRepository.delete(favorite);
    }

    @Override
    public List<FavoriteTeam> findAllByTeamId(Long teamId) {
        return favoriteTeamRepository.findAllByTeam_Id(teamId);
    }

    @Override
    public long countByTeamId(Long teamId) {
        return favoriteTeamRepository.countByTeam_Id(teamId);
    }
}
