package pl.matematykapodstawowka.minigame.persistence;
import org.springframework.data.jpa.repository.JpaRepository;
public interface MinigameCompletionRepository extends JpaRepository<MinigameCompletionEntity,Long>{ boolean existsByUser_IdAndGameId(Long userId,String gameId); long countByUser_Id(Long userId); }