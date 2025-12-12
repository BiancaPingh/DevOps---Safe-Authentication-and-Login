package unitbv.devops.authenticationapi.user;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Getter
@Setter
@NoArgsConstructor
@Entity
@Table(name = "tokens")
public class Token {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    @Column(name = "id", updatable = false, nullable = false)
    private String id;

    // Store both tokens in the same entity
    @Column(name = "access_token", nullable = false, unique = true, length = 2000)
    private String accessToken;

    @Column(name = "refresh_token", nullable = false, unique = true, length = 2000)
    private String refreshToken;

    @Column(nullable = false)
    private boolean blacklisted = false;

    @Column
    private Instant blacklistedAt;

    @Column(nullable = false)
    private Instant createdAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;
}
