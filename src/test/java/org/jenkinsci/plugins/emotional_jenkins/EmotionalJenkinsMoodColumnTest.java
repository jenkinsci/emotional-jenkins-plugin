package org.jenkinsci.plugins.emotional_jenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.FreeStyleProject;
import hudson.model.ListView;
import hudson.model.Result;
import org.htmlunit.html.HtmlImage;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class EmotionalJenkinsMoodColumnTest {

    @Test
    void rendersTheLatestMoodAndLeavesJobsWithoutOneBlank(JenkinsRule j) throws Exception {
        WorkflowJob pipeline = j.createProject(WorkflowJob.class, "with-mood");
        pipeline.setDefinition(new CpsFlowDefinition("currentBuild.result = 'FAILURE'\nemotionalJenkins()", true));
        j.buildAndAssertStatus(Result.FAILURE, pipeline);
        pipeline.setDefinition(new CpsFlowDefinition("echo 'Skip the mood step'", true));
        j.buildAndAssertSuccess(pipeline);

        FreeStyleProject plain = j.createFreeStyleProject("without mood");
        j.buildAndAssertSuccess(plain);

        ListView view = new ListView("moods");
        j.jenkins.addView(view);
        view.add(pipeline);
        view.add(plain);
        assertFalse(view.getColumns().stream().anyMatch(EmotionalJenkinsMoodColumn.class::isInstance));
        view.getColumns().add(new EmotionalJenkinsMoodColumn());

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(view);
            HtmlImage image = page.querySelector("#projectstatus img[alt='Mr. Jenkins is angry']");
            assertNotNull(image);
            assertTrue(image.getSrcAttribute().endsWith("/plugin/emotional-jenkins-plugin/images/angry-jenkins.png"));
            assertEquals(
                    1,
                    page.querySelectorAll("#projectstatus img[alt^='Mr. Jenkins is ']")
                            .size());
            assertNull(wc.getPage(pipeline).querySelector(".emotional-jenkins"));
        }
    }
}
