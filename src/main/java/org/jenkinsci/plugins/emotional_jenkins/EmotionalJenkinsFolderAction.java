package org.jenkinsci.plugins.emotional_jenkins;

import com.cloudbees.hudson.plugins.folder.computed.ComputedFolder;
import edu.umd.cs.findbugs.annotations.NonNull;
import hudson.model.Action;
import hudson.model.Job;
import java.util.Collection;
import java.util.Collections;
import jenkins.branch.MultiBranchProject;
import jenkins.branch.OrganizationFolder;
import jenkins.model.TransientActionFactory;
import org.jenkinsci.plugins.emotional_jenkins.EmotionalJenkinsAction.Mood;
import org.jenkinsci.plugins.variant.OptionalExtension;

/** Shows the worst mood of the branches visible to the user. */
public final class EmotionalJenkinsFolderAction implements Action {

    private final Mood mood;

    private EmotionalJenkinsFolderAction(Mood mood) {
        this.mood = mood;
    }

    public String getImageFileName() {
        return mood.imageFileName;
    }

    public String getAltText() {
        return mood.altText();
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

    private static Collection<? extends Action> aggregate(Collection<? extends MultiBranchProject<?, ?>> projects) {
        Mood worst = null;
        for (MultiBranchProject<?, ?> project : projects) {
            for (Job<?, ?> branch : project.getItems()) {
                EmotionalJenkinsAction action = EmotionalJenkinsProjectAction.Factory.findBuildAction(branch, true);
                if (action != null) {
                    Mood mood = action.currentMood();
                    if (mood == Mood.FURIOUS) {
                        return Collections.singleton(new EmotionalJenkinsFolderAction(mood));
                    }
                    if (worst == null || severity(mood) > severity(worst)) {
                        worst = mood;
                    }
                }
            }
        }
        return worst == null ? Collections.emptySet() : Collections.singleton(new EmotionalJenkinsFolderAction(worst));
    }

    private static int severity(Mood mood) {
        return switch (mood) {
            case FURIOUS -> 6;
            case ANGRY -> 5;
            case WORRIED -> 4;
            case DISAPPOINTED -> 3;
            case NERVOUS -> 2;
            case HAPPY -> 1;
            case RELIEVED -> 0;
        };
    }

    @OptionalExtension(requirePlugins = "branch-api")
    @SuppressWarnings("rawtypes")
    public static final class Factory extends TransientActionFactory<ComputedFolder> {
        @Override
        public Class<ComputedFolder> type() {
            return ComputedFolder.class;
        }

        @Override
        public Class<? extends Action> actionType() {
            return EmotionalJenkinsFolderAction.class;
        }

        @NonNull
        @Override
        public Collection<? extends Action> createFor(@NonNull ComputedFolder target) {
            if (target instanceof MultiBranchProject<?, ?> project) {
                return aggregate(Collections.singleton(project));
            }
            if (target instanceof OrganizationFolder organization) {
                return aggregate(organization.getItems());
            }
            return Collections.emptySet();
        }
    }
}
