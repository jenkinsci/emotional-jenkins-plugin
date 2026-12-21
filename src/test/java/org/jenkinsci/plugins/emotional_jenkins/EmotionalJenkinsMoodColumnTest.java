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
            HtmlImage image = page.querySelector("#projectstatus img[alt='Mr. Jenkins is angry (build failed)']");
            assertNotNull(image);
            assertEquals(image.getAltAttribute(), image.getAttribute("title"));
            assertTrue(image.getSrcAttribute().endsWith("/plugin/emotional-jenkins-plugin/images/angry-jenkins.png"));
            assertEquals(
                    1,
                    page.querySelectorAll("#projectstatus img[alt^='Mr. Jenkins is ']")
                            .size());
            assertNull(wc.getPage(pipeline).querySelector(".emotional-jenkins"));
        }
    }

    @Test
    void onlySearchesTheTwentyMostRecentBuilds(JenkinsRule j) throws Exception {
        FreeStyleProject job = j.createFreeStyleProject("old-mood");
        job.getPublishersList().add(new EmotionalJenkinsPublisher());
        j.buildAndAssertSuccess(job);
        job.getPublishersList().clear();
        for (int i = 0; i < 19; i++) {
            j.buildAndAssertSuccess(job);
        }

        ListView view = new ListView("moods");
        j.jenkins.addView(view);
        view.add(job);
        EmotionalJenkinsMoodColumn column = new EmotionalJenkinsMoodColumn();
        view.getColumns().add(column);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertNotNull(wc.<HtmlPage>getPage(view)
                    .querySelector("#projectstatus img[alt='Mr. Jenkins is happy (build successful)']"));
            j.buildAndAssertSuccess(job);
            job._getRuns().purgeCache();
            assertFalse(job._getRuns().getLoadedBuilds().containsKey(1));
            assertNull(column.findMood(job));
            assertFalse(job._getRuns().getLoadedBuilds().containsKey(1));
            assertNull(wc.<HtmlPage>getPage(view)
                    .querySelector("#projectstatus img[alt='Mr. Jenkins is happy (build successful)']"));
        }
    }
}
