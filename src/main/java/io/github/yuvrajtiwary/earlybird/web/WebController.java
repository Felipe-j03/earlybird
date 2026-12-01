package io.github.yuvrajtiwary.earlybird.web;

import io.github.yuvrajtiwary.earlybird.config.ConditionalOnRole;
import io.github.yuvrajtiwary.earlybird.config.EarlyBirdProperties;
import io.github.yuvrajtiwary.earlybird.config.Role;
import io.github.yuvrajtiwary.earlybird.telegram.Cards;
import jakarta.servlet.http.HttpServletRequest;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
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
    /** Fledgling, EarlyBird's sibling for mock interviews (issue #93). */
    static final String FLEDGLING = "https://ai-mock-interview-dev2.vercel.app/";

    private final PublicData data;
    private final String botUsername;
    private final String publicBaseUrl;
    private final String previewImage;
    private final ObjectProvider<BuildProperties> buildProperties;
    private final Environment environment;

    WebController(PublicData data, EarlyBirdProperties properties, ObjectProvider<BuildProperties> buildProperties,
            Environment environment) {
        this.data = data;
        this.botUsername = properties.telegram().botUsername();
        this.publicBaseUrl = properties.publicBaseUrl().toString().replaceAll("/+$", "");
        this.previewImage = new Cards(publicBaseUrl).url(Cards.Card.WELCOME);
        this.buildProperties = buildProperties;
        this.environment = environment;
    }

    @ModelAttribute
    void common(Model model, HttpServletRequest request) {
        model.addAttribute("telegramUrl", "https://t.me/" + botUsername);
        model.addAttribute("githubUrl", GITHUB);
        model.addAttribute("fledglingUrl", FLEDGLING);
        model.addAttribute("pageUrl", publicBaseUrl + request.getServletPath());
        model.addAttribute("previewImage", previewImage);
    }

    /**
     * The home page's logo cloud (issue #98): companies whose boards EarlyBird watches, Indian and global in turn,
     * by domain and name. Wordmarks only, since a small icon over a tiny name is unreadable at logo-cloud size. Each
     * has a light silhouette in {@code static/img/cloud/}, made by scripts/logos/LogoCloud.java (WebControllerTest
     * checks both).
     */
    static final Map<String, String> LOGO_CLOUD = logoCloud("stripe.com", "Stripe", "cred.club", "CRED",
            "openai.com", "OpenAI", "groww.in", "Groww", "anthropic.com", "Anthropic", "paytm.com", "Paytm",
            "mongodb.com", "MongoDB", "atlan.com", "Atlan", "spotify.com", "Spotify", "inmobi.com", "InMobi",
            "coinbase.com", "Coinbase", "druva.com", "Druva", "airbnb.com", "Airbnb", "wingify.com", "Wingify",
            "gitlab.com", "GitLab", "tekion.com", "Tekion", "elevenlabs.io", "ElevenLabs", "truecaller.com",
            "Truecaller", "cohere.com", "Cohere", "uipath.com", "UiPath", "reddit.com", "Reddit", "okta.com", "Okta",
            "duolingo.com", "Duolingo", "twilio.com", "Twilio", "scale.com", "Scale AI", "webflow.com", "Webflow");

    private static Map<String, String> logoCloud(String... domainsAndNames) {
        Map<String, String> logos = new LinkedHashMap<>();
        for (int i = 0; i < domainsAndNames.length; i += 2) {
            logos.put(domainsAndNames[i], domainsAndNames[i + 1]);
        }
        return Collections.unmodifiableMap(logos);
    }

    @GetMapping("/")
    String home(Model model) {
        model.addAttribute("home", data.home());
        model.addAttribute("latest", data.newestTechJobs());
        model.addAttribute("logos", LOGO_CLOUD);
        return "index";
    }

    @GetMapping("/live")
    String live(@RequestParam(required = false) String role, @RequestParam(required = false) String where,
            @RequestParam(required = false) String level, @RequestParam(required = false) String q, Model model) {
        LiveFilter filter = LiveFilter.of(role, where, level, q);
        model.addAttribute("rows", data.live(filter.query()));
        model.addAttribute("filter", filter);
        model.addAttribute("roles", Format.ROLES);
        model.addAttribute("places", LiveFilter.PLACES);
        model.addAttribute("levels", LiveFilter.LEVELS);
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
