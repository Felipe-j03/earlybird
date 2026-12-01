package io.github.yuvrajtiwary.earlybird.web;

import static org.assertj.core.api.Assertions.assertThat;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;
import org.thymeleaf.templateresolver.ClassLoaderTemplateResolver;

/** Issue #26: optional build metadata is rendered without a separate Spring application context. */
class WebControllerTest {

    private static final String SHA = "0123456789abcdef0123456789abcdef01234567";

    @Test
    void validCommitUsesShortTextAndFullLink() {
        var model = new ExtendedModelMap();
        WebController.addBuildMetadata(model, "1.2.0", SHA);

        assertThat(model).containsEntry("buildVersion", "1.2.0")
                .containsEntry("buildCommit", "0123456")
                .containsEntry("buildCommitUrl", WebController.GITHUB + "/commit/" + SHA);
    }

    @Test
    void unavailableOrInvalidCommitsAreNotLinked() {
        for (String commit : new String[] {null, "", "unknown", "dev", "abcdef", "abcdefg", SHA + "0"}) {
            var model = new ExtendedModelMap();
            WebController.addBuildMetadata(model, "1.2.0", commit);

            assertThat(model).as("commit: %s", commit).containsOnlyKeys("buildVersion");
        }
    }

    @Test
    void absentOrBlankVersionIsOmitted() {
        for (String version : new String[] {null, "", " "}) {
            var model = new ExtendedModelMap();
            WebController.addBuildMetadata(model, version, SHA);

            assertThat(model).doesNotContainKey("buildVersion").containsEntry("buildCommit", "0123456");
        }
    }

    @Test
    void commitWithoutVersionRendersWithoutVersionLabel() {
        var resolver = new ClassLoaderTemplateResolver();
        resolver.setPrefix("templates/");
        resolver.setSuffix(".html");
        resolver.setTemplateMode("HTML");
        var engine = new SpringTemplateEngine();
        engine.setTemplateResolver(resolver);

        var model = new ExtendedModelMap();
        WebController.addBuildMetadata(model, null, SHA);
        model.addAttribute("status", new PublicData.Status(true, "OK", "OK", "never", "unknown"));
        model.addAttribute("githubUrl", WebController.GITHUB);
        var context = new Context();
        context.setVariables(model);

        assertThat(engine.process("status", context)).contains("commit <a", "0123456",
                WebController.GITHUB + "/commit/" + SHA).doesNotContain("Version");
    }

    @Test
    void theHomePageListsTheNewestTechJobsInIndia() {
        List<PublicData.LiveRow> newestFirst = new ArrayList<>();
        newestFirst.add(row("Regional Sales Director", "other", "Mumbai, IN"));
        newestFirst.add(row("Still being tagged", null, "Pune"));
        newestFirst.add(row("Backend Engineer, London", "backend", "London, GB"));
        newestFirst.add(row("Backend Engineer, Indianapolis", "backend", "Indianapolis, IN"));
        for (int i = 1; i <= 6; i++) {
            newestFirst.add(row("Engineer " + i, i % 2 == 0 ? "frontend" : "backend", "Bengaluru, Karnataka, IN"));
        }

        assertThat(WebController.newestTechJobsInIndia(newestFirst)).extracting(PublicData.LiveRow::title)
                .containsExactly("Engineer 1", "Engineer 2", "Engineer 3", "Engineer 4", "Engineer 5");
        assertThat(WebController.newestTechJobsInIndia(List.of(row("Sales", "other", "Pune")))).isEmpty();
    }

    private static PublicData.LiveRow row(String title, String role, String location) {
        return new PublicData.LiveRow("Acme", title, location, "", role, "just now", "https://jobs.example.com/1",
                Instant.parse("2026-12-01T00:00:00Z"));
    }
}
