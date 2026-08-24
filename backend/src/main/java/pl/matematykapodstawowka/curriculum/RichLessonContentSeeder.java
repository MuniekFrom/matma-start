package pl.matematykapodstawowka.curriculum;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.matematykapodstawowka.curriculum.persistence.LessonEnrichmentEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonEnrichmentRepository;
import pl.matematykapodstawowka.curriculum.persistence.LessonEntity;
import pl.matematykapodstawowka.curriculum.persistence.LessonRepository;

import java.util.ArrayList;
import java.util.List;

@Component
@Profile("!e2e")
@Order(3)
public class RichLessonContentSeeder implements ApplicationRunner {

    private static final Logger LOGGER = LoggerFactory.getLogger(RichLessonContentSeeder.class);

    private final LessonRepository lessonRepository;
    private final LessonEnrichmentRepository enrichmentRepository;
    private final RichLessonContentFactory contentFactory;

    public RichLessonContentSeeder(
            LessonRepository lessonRepository,
            LessonEnrichmentRepository enrichmentRepository,
            RichLessonContentFactory contentFactory
    ) {
        this.lessonRepository = lessonRepository;
        this.enrichmentRepository = enrichmentRepository;
        this.contentFactory = contentFactory;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        List<LessonEnrichmentEntity> enrichments = new ArrayList<>();

        for (LessonEntity lesson : lessonRepository.findAll()) {
            if (enrichmentRepository.existsById(lesson.getId())) {
                continue;
            }
            RichLessonContentFactory.GeneratedEnrichment content = contentFactory.create(lesson);
            enrichments.add(new LessonEnrichmentEntity(
                    lesson.getId(),
                    content.prerequisites(),
                    content.conceptExplanation(),
                    content.keyTerms(),
                    content.realLifeContext(),
                    content.whyItWorks(),
                    content.quickCheckQuestion(),
                    content.quickCheckAnswer()
            ));
        }

        if (!enrichments.isEmpty()) {
            enrichmentRepository.saveAll(enrichments);
        }
        LOGGER.info("Uzupełniono bogatą treść dla {} lekcji.", enrichments.size());
    }
}
