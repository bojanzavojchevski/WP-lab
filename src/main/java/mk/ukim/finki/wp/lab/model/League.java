package mk.ukim.finki.wp.lab.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;
import lombok.NoArgsConstructor;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "leagues")
@Getter
@Setter
@NoArgsConstructor
public class League {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;
    private String country;
    private String description;

    @Column(unique = true)
    private String managerUsername;

    @OneToMany(mappedBy = "league")
    private List<Team> teams = new ArrayList<>();

    public League(String name, String country, String description) {
        this.name = name;
        this.country = country;
        this.description = description;
    }
}
