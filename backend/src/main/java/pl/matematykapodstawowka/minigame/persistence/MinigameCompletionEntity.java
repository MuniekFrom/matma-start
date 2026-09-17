package pl.matematykapodstawowka.minigame.persistence;
import jakarta.persistence.*;
import pl.matematykapodstawowka.account.persistence.UserAccountEntity;
import java.time.Instant;
@Entity @Table(name="minigame_completions", uniqueConstraints=@UniqueConstraint(name="uq_minigame_completion_user_game", columnNames={"user_id","game_id"}))
public class MinigameCompletionEntity { @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id; @ManyToOne(fetch=FetchType.LAZY,optional=false) @JoinColumn(name="user_id",nullable=false) private UserAccountEntity user; @Column(name="game_id",nullable=false,length=60) private String gameId; @Column(name="completed_at",nullable=false) private Instant completedAt; protected MinigameCompletionEntity(){} public MinigameCompletionEntity(UserAccountEntity user,String gameId){this.user=user;this.gameId=gameId;this.completedAt=Instant.now();} }