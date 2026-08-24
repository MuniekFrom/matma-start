package pl.matematykapodstawowka.mistakebook;

import java.util.List;

public record MistakeNotebookResponse(
        long activeCount,
        long resolvedCount,
        long totalMistakes,
        int recoveryRate,
        List<MistakeNotebookEntryResponse> entries
) {
}
