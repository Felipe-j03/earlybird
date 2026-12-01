package io.github.yuvrajtiwary.earlybird.common;

import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/**
 * A link that starts a mock interview for one job, from {@code PREP_LINK_TEMPLATE} (issue #96). By default it opens
 * Fledgling, EarlyBird's sibling for mock interviews, with the job's title, company and skills filled in. The alert's
 * Mock interview button and the website's Practice links (issue #98) both use it, so they always agree.
 *
 * <p>The template's {@code {title}}, {@code {company}} and {@code {skills}} are replaced URL-encoded; skills are
 * comma-separated, at most {@link #MAX_SKILLS}. A blank template turns the links off.
 */
public final class PrepLink {

    /** Enough to shape the questions; more would only make the link long. */
    public static final int MAX_SKILLS = 6;

    private final String template;

    public PrepLink(String template) {
        this.template = template == null ? "" : template.strip();
    }

    public boolean enabled() {
        return !template.isEmpty();
    }

    /** @return the link for this job, or null when the template is blank */
    public String forJob(String title, String company, List<String> skills) {
        if (!enabled()) {
            return null;
        }
        List<String> some = skills == null ? List.of() : skills.size() > MAX_SKILLS ? skills.subList(0, MAX_SKILLS) : skills;
        return template.replace("{title}", encode(title))
                .replace("{company}", encode(company))
                .replace("{skills}", encode(String.join(",", some)));
    }

    private static String encode(String s) {
        return URLEncoder.encode(s == null ? "" : s, StandardCharsets.UTF_8);
    }
}
