package mk.ukim.finki.wp.lab.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Entity
@Table(name = "favorite_teams", uniqueConstraints =
        @UniqueConstraint(columnNames = {"username", "team_id"}))
@Getter
@Setter
@NoArgsConstructor
public class FavoriteTeam {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String username;

    @ManyToOne(optional = false)
    @JoinColumn(name = "team_id", nullable = false)
    private Team team;

    public FavoriteTeam(String username, Team team) {
        this.username = username;
        this.team = team;
    }
}
