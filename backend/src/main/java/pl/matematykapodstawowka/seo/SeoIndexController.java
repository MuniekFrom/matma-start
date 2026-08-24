package pl.matematykapodstawowka.seo;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/seo")
public class SeoIndexController {

    private final SeoIndexService seoIndexService;

    public SeoIndexController(SeoIndexService seoIndexService) {
        this.seoIndexService = seoIndexService;
    }

    @GetMapping("/index")
    public SeoIndexResponse getIndex() {
        return seoIndexService.getIndex();
    }
}
