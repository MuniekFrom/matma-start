package pl.matematykapodstawowka.statistics;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/statistics")
public class PublicStatisticsController {

    private final PublicStatisticsService statisticsService;

    public PublicStatisticsController(PublicStatisticsService statisticsService) {
        this.statisticsService = statisticsService;
    }

    @GetMapping
    public PublicStatisticsResponse getStatistics() {
        return statisticsService.getStatistics();
    }
}
