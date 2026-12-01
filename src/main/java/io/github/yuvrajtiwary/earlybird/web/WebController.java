package io.github.yuvrajtiwary.earlybird.web;

import io.github.yuvrajtiwary.earlybird.config.ConditionalOnRole;
import io.github.yuvrajtiwary.earlybird.config.EarlyBirdProperties;
import io.github.yuvrajtiwary.earlybird.config.Role;
import io.github.yuvrajtiwary.earlybird.poller.CatchUp;
import java.util.List;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.boot.info.BuildProperties;
import org.springframework.core.env.Environment;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestParam;

/** The pages (spec 3.12). Server-rendered; Thymeleaf escapes every value, so posting text can't inject HTML. */
@Controller
@ConditionalOnRole(Role.WEB)
class WebController {

    static final String GITHUB = "https://github.com/yuvrajtiwary-bitmesraece/earlybird";

    private final PublicData data;
    private final String botUsername;
    private final ObjectProvider<BuildProperties> buildProperties;
    private final Environment environment;

    WebController(PublicData data, EarlyBirdProperties properties, ObjectProvider<BuildProperties> buildProperties,
            Environment environment) {
        this.data = data;
        this.botUsername = properties.telegram().botUsername();
        this.buildProperties = buildProperties;
        this.environment = environment;
    }

    @ModelAttribute
    void common(Model model) {
        model.addAttribute("telegramUrl", "https://t.me/" + botUsername);
        model.addAttribute("githubUrl", GITHUB);
    }

    /** How many of the newest postings the home page shows, from /live's cached list (no extra query). */
    static final int HOME_LATEST = 5;

    @GetMapping("/")
    String home(Model model) {
        model.addAttribute("home", data.home());
        model.addAttribute("latest", newestTechJobsInIndia(data.live(null)));
        return "index";
    }

    /**
     * The newest postings in India that the tagger has placed in a tech role. /live shows every posting, but the
     * home page's list stands for what EarlyBird is for: a sales role, one still being tagged or a job in London
     * would mislead.
     */
    static List<PublicData.LiveRow> newestTechJobsInIndia(List<PublicData.LiveRow> newestFirst) {
        return newestFirst.stream()
                .filter(p -> p.role() != null && Format.ROLES.containsKey(p.role()))
                .filter(p -> CatchUp.isIndian(p.location()))
                .limit(HOME_LATEST)
                .toList();
    }

    @GetMapping("/live")
    String live(@RequestParam(required = false) String role, Model model) {
        String selected = Format.role(role).orElse(null);
        model.addAttribute("rows", data.live(selected));
        model.addAttribute("roles", Format.ROLES);
        model.addAttribute("selected", selected);
        return "live";
    }

    @GetMapping("/stats")
    String stats(Model model) {
        model.addAttribute("stats", data.stats());
        return "stats";
    }

    @GetMapping("/privacy")
    String privacy() {
        return "privacy";
    }

    @GetMapping("/status")
    String status(Model model) {
        model.addAttribute("status", data.status());
        BuildProperties build = buildProperties.getIfAvailable();
        addBuildMetadata(model, build == null ? null : build.getVersion(), environment.getProperty("info.app.commit"));
        return "status";
    }

    static void addBuildMetadata(Model model, String version, String commit) {
        if (version != null && !version.isBlank()) {
            model.addAttribute("buildVersion", version);
        }
        if (commit != null && commit.matches("(?i)[0-9a-f]{7,40}")) {
            model.addAttribute("buildCommit", commit.substring(0, 7));
            model.addAttribute("buildCommitUrl", GITHUB + "/commit/" + commit);
        }
    }
}
