package pl.matematykapodstawowka.matura.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface MaturaProgressRepository extends JpaRepository<MaturaProgressEntity, Long> {
    Optional<MaturaProgressEntity> findByUser_Id(Long userId);
}
