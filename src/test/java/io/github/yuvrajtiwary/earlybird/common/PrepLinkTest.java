package io.github.yuvrajtiwary.earlybird.common;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

/** Issues #96 and #98: one link builder for the alert's Mock interview button and the website's Practice links. */
class PrepLinkTest {

    private static final String TEMPLATE = "https://prep.example/new?type=technical&role={title}&company={company}&skills={skills}";

    @Test
    void fillsTheJobInUrlEncodedWithAtMostSixSkills() {
        String link = new PrepLink(TEMPLATE).forJob("SDE I (Backend) & Infra", "R&D Labs",
                List.of("Java", "C++", "Spring Boot", "Kafka", "SQL", "Go", "Rust"));

        assertThat(link).isEqualTo("https://prep.example/new?type=technical&role=SDE+I+%28Backend%29+%26+Infra"
                + "&company=R%26D+Labs&skills=Java%2CC%2B%2B%2CSpring+Boot%2CKafka%2CSQL%2CGo");
    }

    @Test
    void missingPartsAreEmptyAndABlankTemplateTurnsLinksOff() {
        assertThat(new PrepLink(TEMPLATE).forJob(null, "Acme", null)).endsWith("role=&company=Acme&skills=");
        assertThat(new PrepLink("  ").forJob("SDE", "Acme", List.of())).isNull();
        assertThat(new PrepLink(null).enabled()).isFalse();
    }
}
