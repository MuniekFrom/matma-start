package pl.matematykapodstawowka.curriculum.persistence;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface GradeRepository extends JpaRepository<GradeEntity, Integer> {
    List<GradeEntity> findAllByOrderByNumberAsc();
}
