package com.deployguard.analysis;

import com.deployguard.analysis.engine.ReleaseHistory;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.assertj.core.api.Assertions.assertThat;

class ReleaseHistoryTest {
    private final List<Set<String>> history = List.of(Set.of("api","client"),Set.of("api","client"),
            Set.of("api","client"),Set.of("api","client"),Set.of("api"));

    @Test void ranksFlaggedPathsAndExplainsMissingCompanion() {
        var result = ReleaseHistory.summarize(history, 6, Set.of("api"), Set.of("api"), true);
        assertThat(result.inspected()).isEqualTo(5);
        assertThat(result.hotspots()).containsExactly(new ReleaseHistory.Hotspot("api",5));
        assertThat(result.related()).containsExactly(new ReleaseHistory.Related("api","client",4,5));
    }
    @Test void suppressesSuggestionsWhenFilesAreMissingAlreadyChangedOrHistoryIsSparse() {
        assertThat(ReleaseHistory.summarize(history,5,Set.of("api"),Set.of(),false).related()).isEmpty();
        assertThat(ReleaseHistory.summarize(history,5,Set.of("api","client"),Set.of(),true).related()).isEmpty();
        assertThat(ReleaseHistory.summarize(history.subList(0,2),2,Set.of("api"),Set.of(),true).related()).isEmpty();
    }
}
