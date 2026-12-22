package org.jenkinsci.plugins.emotional_jenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;

import hudson.model.Result;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class StreakMoodTest {

    @Test
    void furiousFromThirdFailureUntilFirstSuccess(JenkinsRule j) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class, "streak");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.FAILURE, "furious");
        assertMood(j, p, Result.FAILURE, "furious");
        assertMood(j, p, Result.SUCCESS, "relieved");
        assertMood(j, p, Result.SUCCESS, "happy");
    }

    @Test
    void onlyConsecutiveFailuresCount(JenkinsRule j) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class, "interrupted");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.UNSTABLE, "worried");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.ABORTED, "disappointed");
        assertMood(j, p, Result.SUCCESS, "happy");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.NOT_BUILT, "disappointed");
        assertMood(j, p, Result.FAILURE, "angry");
        assertMood(j, p, Result.SUCCESS, "relieved");
    }

    private static void assertMood(JenkinsRule j, WorkflowJob p, Result result, String mood) throws Exception {
        p.setDefinition(new CpsFlowDefinition("currentBuild.result = '" + result + "'\nemotionalJenkins()", true));
        WorkflowRun run = j.buildAndAssertStatus(result, p);
        EmotionalJenkinsAction action = run.getAction(EmotionalJenkinsAction.class);
        assertEquals(mood, action.getMood());
        assertEquals(mood + "-jenkins.png", action.getImageFileName());
        if (mood.equals("disappointed") || mood.equals("furious") || mood.equals("relieved") || mood.equals("worried")) {
            try (JenkinsRule.WebClient wc = j.createWebClient()) {
                org.htmlunit.html.HtmlPage page = wc.getPage(run);
                NervousMoodTest.assertMarker(page, mood);
                NervousMoodTest.assertImage(page, mood);
            }
        }
    }
}
