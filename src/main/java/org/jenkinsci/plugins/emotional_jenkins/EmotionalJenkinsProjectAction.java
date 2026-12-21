package org.jenkinsci.plugins.emotional_jenkins;

import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.Extension;
import hudson.model.Action;
import hudson.model.Job;
import hudson.model.Run;
import java.util.Collection;
import java.util.Collections;
import jenkins.model.TransientActionFactory;

/**
 * Shows Mr. Jenkins on the job page. While the latest build is running and already has the Emotional Jenkins action,
 * he shows its (nervous) mood; otherwise he shows the mood of the last completed build that ran the step.
 */
public final class EmotionalJenkinsProjectAction implements Action {

    private final EmotionalJenkinsAction buildAction;

    EmotionalJenkinsProjectAction(EmotionalJenkinsAction buildAction) {
        this.buildAction = buildAction;
    }

    public String getMood() {
        return buildAction.getMood();
    }

    public String getAltText() {
        return buildAction.getAltText();
    }

    public String getImageFileName() {
        return buildAction.getImageFileName();
    }

    public String getMoodUrl() {
        return buildAction.getMoodUrl();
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
        return null;
    }

    @Extension
    @SuppressWarnings("rawtypes")
    public static final class Factory extends TransientActionFactory<Job> {

        private static final int MOOD_HISTORY_LIMIT = 20;

        @Override
        public Class<Job> type() {
            return Job.class;
        }

        @NonNull
        @Override
        public Collection<? extends Action> createFor(@NonNull Job target) {
            EmotionalJenkinsAction action = findBuildAction(target, false);
            if (action == null) {
                return Collections.emptySet();
            }
            return Collections.singleton(new EmotionalJenkinsProjectAction(action));
        }

        static EmotionalJenkinsAction findBuildAction(Job<?, ?> job, boolean searchHistory) {
            if (!searchHistory) {
                Run<?, ?> last = job.getLastBuild();
                EmotionalJenkinsAction action = null;
                if (last != null && last.isBuilding()) {
                    action = last.getAction(EmotionalJenkinsAction.class);
                }
                if (action == null) {
                    Run<?, ?> completed = job.getLastCompletedBuild();
                    action = completed == null ? null : completed.getAction(EmotionalJenkinsAction.class);
                }
                return action;
            }

            int remaining = MOOD_HISTORY_LIMIT;
            for (Run<?, ?> build = job.getLastBuild(); build != null; build = build.getPreviousBuild()) {
                EmotionalJenkinsAction action = build.getAction(EmotionalJenkinsAction.class);
                if (action != null) {
                    return action;
                }

                if (--remaining == 0) {
                    break;
                }
            }
            return null;
        }
    }
}
