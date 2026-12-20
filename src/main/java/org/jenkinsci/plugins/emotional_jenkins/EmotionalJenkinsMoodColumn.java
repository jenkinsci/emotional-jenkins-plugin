package org.jenkinsci.plugins.emotional_jenkins;

import hudson.Extension;
import hudson.model.Job;
import hudson.model.TopLevelItem;
import hudson.views.ListViewColumn;
import hudson.views.ListViewColumnDescriptor;
import org.kohsuke.stapler.DataBoundConstructor;

public final class EmotionalJenkinsMoodColumn extends ListViewColumn {

    @DataBoundConstructor
    public EmotionalJenkinsMoodColumn() {}

    public EmotionalJenkinsAction findMood(TopLevelItem item) {
        return item instanceof Job<?, ?> job ? EmotionalJenkinsProjectAction.Factory.findBuildAction(job, true) : null;
    }

    @Extension
    public static final class DescriptorImpl extends ListViewColumnDescriptor {
        @Override
        public String getDisplayName() {
            return "Mr. Jenkins mood";
        }

        @Override
        public boolean shownByDefault() {
            return false;
        }
    }
}
