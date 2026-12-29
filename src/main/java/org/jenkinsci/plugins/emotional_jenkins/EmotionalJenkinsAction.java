package org.jenkinsci.plugins.emotional_jenkins;

import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import hudson.model.Item;
import hudson.model.Result;
import hudson.model.Run;
import hudson.util.HttpResponses;
import java.util.Map;
import jenkins.model.RunAction2;
import org.kohsuke.stapler.HttpResponse;
import org.kohsuke.stapler.StaplerResponse2;
import org.kohsuke.stapler.verb.GET;

/**
 * Attached to a build by {@link EmotionalJenkinsPublisher}. The mood is computed from the build when the page is
 * rendered: Mr. Jenkins is nervous while the build is running, and reacts to the result and recent build history
 * once it has finished. So a Pipeline step called from {@code post { always { ... } }} still reflects the final result.
 */
public final class EmotionalJenkinsAction implements RunAction2 {

    /** Result stored by plugin versions up to 2.x; kept so old build records still load. */
    @SuppressFBWarnings(value = "UWF_UNWRITTEN_FIELD", justification = "Populated by XStream from old build records")
    private Result result;

    private transient Run<?, ?> run;

    public EmotionalJenkinsAction() {}

    @Override
    public void onAttached(Run<?, ?> r) {
        this.run = r;
    }

    @Override
    public void onLoad(Run<?, ?> r) {
        this.run = r;
    }

    @Override
    public String getIconFileName() {
        return null;
    }

    @Override
    public String getDisplayName() {
        return null;
    }

    @Override
    public String getUrlName() {
        return "emotional-jenkins";
    }

    public String getMoodUrl() {
        return run == null ? null : run.getParent().getUrl() + run.getNumber() + '/' + getUrlName() + "/mood";
    }

    @GET
    public HttpResponse doMood(StaplerResponse2 response) {
        if (run == null) {
            return HttpResponses.notFound();
        }
        run.checkPermission(Item.READ);
        response.setHeader("Cache-Control", "no-store");
        Mood mood = currentMood();
        return HttpResponses.okJSON(
                Map.of("mood", mood.id(), "imageFileName", mood.imageFileName, "altText", mood.altText()));
    }

    /** @return the build result, or {@code null} while the build is still running without a result. */
    public Result getResult() {
        if (run != null && run.getResult() != null) {
            return run.getResult();
        }
        return result;
    }

    /** @return the image Mr. Jenkins should show for the current state of the build. */
    public String getImageFileName() {
        return currentMood().imageFileName;
    }

    /**
     * @return {@code nervous}, {@code happy}, {@code relieved}, {@code worried},
     *         {@code angry}, {@code furious} or {@code disappointed}.
     */
    public String getMood() {
        return currentMood().id();
    }

    public String getAltText() {
        return currentMood().altText();
    }

    public String getBuildUrl() {
        return run == null ? null : run.getUrl();
    }

    public String getBuildNumber() {
        return run == null ? null : Integer.toString(run.getNumber());
    }

    public String getHistoryAltText() {
        return run == null ? getAltText() : Messages.Mood_History(getBuildNumber(), getAltText());
    }

    private Mood currentMood() {
        if (run != null && run.isBuilding()) {
            return Mood.NERVOUS;
        }
        Result current = getResult();
        if (Result.SUCCESS.equals(current) && previousBuildsFailed(1)) {
            return Mood.RELIEVED;
        }
        if (Result.FAILURE.equals(current) && previousBuildsFailed(2)) {
            return Mood.FURIOUS;
        }
        return Mood.of(current);
    }

    private boolean previousBuildsFailed(int count) {
        if (run == null) {
            return false;
        }
        Run<?, ?> previous = run;
        for (int i = 0; i < count; i++) {
            previous = previous.getPreviousCompletedBuild();
            if (previous == null || !Result.FAILURE.equals(previous.getResult())) {
                return false;
            }
        }
        return true;
    }

    enum Mood {
        NERVOUS("nervous-jenkins.png"),
        HAPPY("happy-jenkins.png"),
        RELIEVED("relieved-jenkins.png"),
        WORRIED("worried-jenkins.png"),
        ANGRY("angry-jenkins.png"),
        FURIOUS("furious-jenkins.png"),
        DISAPPOINTED("disappointed-jenkins.png");

        final String imageFileName;

        Mood(String imageFileName) {
            this.imageFileName = imageFileName;
        }

        String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }

        String altText() {
            return switch (this) {
                case NERVOUS -> Messages.Mood_Nervous();
                case HAPPY -> Messages.Mood_Happy();
                case RELIEVED -> Messages.Mood_Relieved();
                case WORRIED -> Messages.Mood_Worried();
                case ANGRY -> Messages.Mood_Angry();
                case FURIOUS -> Messages.Mood_Furious();
                case DISAPPOINTED -> Messages.Mood_Disappointed();
            };
        }

        static Mood of(Result result) {
            if (Result.FAILURE.equals(result)) {
                return ANGRY;
            }
            if (Result.UNSTABLE.equals(result)) {
                return WORRIED;
            }
            if (Result.ABORTED.equals(result) || Result.NOT_BUILT.equals(result)) {
                return DISAPPOINTED;
            }
            return HAPPY;
        }
    }
}
