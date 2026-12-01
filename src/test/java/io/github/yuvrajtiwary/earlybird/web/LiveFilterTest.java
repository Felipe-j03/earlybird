package io.github.yuvrajtiwary.earlybird.web;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.yuvrajtiwary.earlybird.poller.CatchUp;
import org.junit.jupiter.api.Test;

/** Issue #94: /live's filters, read from a query string anyone can edit. */
class LiveFilterTest {

    @Test
    void knownValuesAreKeptAndAnythingElseMeansNoFilter() {
        assertThat(LiveFilter.of("Backend", " INDIA ", "fresher", "  java   spring ")).isEqualTo(
                new LiveFilter("backend", "india", "fresher", "java spring"));
        assertThat(LiveFilter.of("other", "mars", "ceo", "   ")).isEqualTo(LiveFilter.NONE);
        assertThat(LiveFilter.of(null, null, null, null)).isEqualTo(LiveFilter.NONE);
        assertThat(LiveFilter.NONE.active()).isFalse();
        assertThat(LiveFilter.of(null, null, null, "x").active()).isTrue();
    }

    @Test
    void aLongSearchIsCutToSixtyCharacters() {
        assertThat(LiveFilter.of(null, null, null, "a".repeat(200)).q()).hasSize(LiveFilter.MAX_QUERY);
    }

    @Test
    void eachFilterBecomesPartOfTheQuery() {
        var india = LiveFilter.of("frontend", "india", "internship", "react").query();
        assertThat(india.roles()).containsExactly("frontend");
        assertThat(india.locationPattern()).isEqualTo(CatchUp.INDIA_LOCATION);
        assertThat(india.remote()).isFalse();
        assertThat(india.internship()).isTrue();
        assertThat(india.fresherFriendly()).isFalse();
        assertThat(india.text()).isEqualTo("react");

        var remote = LiveFilter.of(null, "remote", "fresher", null).query();
        assertThat(remote.roles()).isNull();
        assertThat(remote.locationPattern()).isNull();
        assertThat(remote.remote()).isTrue();
        assertThat(remote.fresherFriendly()).isTrue();
    }
}
