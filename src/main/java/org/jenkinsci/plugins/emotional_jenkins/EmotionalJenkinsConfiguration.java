package org.jenkinsci.plugins.emotional_jenkins;

import hudson.Extension;
import hudson.model.Run;
import hudson.model.TaskListener;
import hudson.model.listeners.RunListener;
import jenkins.model.GlobalConfiguration;
import org.jenkinsci.Symbol;
import org.kohsuke.stapler.DataBoundSetter;

@Extension
@Symbol("emotionalJenkins")
public final class EmotionalJenkinsConfiguration extends GlobalConfiguration {
    private boolean enabled;

    public EmotionalJenkinsConfiguration() {
        load();
    }

    public boolean isEnabled() {
        return enabled;
    }

    @DataBoundSetter
    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
        save();
    }

    @Extension
    public static final class Listener extends RunListener<Run<?, ?>> {
        @Override
        public void onStarted(Run<?, ?> run, TaskListener listener) {
            EmotionalJenkinsConfiguration config = GlobalConfiguration.all().get(EmotionalJenkinsConfiguration.class);
            if (config != null && config.isEnabled()) {
                EmotionalJenkinsPublisher.attach(run);
            }
        }
    }
}
