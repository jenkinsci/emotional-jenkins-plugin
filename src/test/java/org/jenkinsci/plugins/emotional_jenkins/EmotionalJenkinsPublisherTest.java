package org.jenkinsci.plugins.emotional_jenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.tasks.Builder;
import org.htmlunit.html.HtmlAnchor;
import org.htmlunit.html.HtmlImage;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.FailureBuilder;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.UnstableBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class EmotionalJenkinsPublisherTest {

    @Test
    void freestyleSuccessKeepsBuildGreenAndIsHappy(JenkinsRule j) throws Exception {
        FreeStyleBuild build = runFreestyle(j, null, Result.SUCCESS);
        assertEquals("happy", build.getAction(EmotionalJenkinsAction.class).getMood());
    }

    @Test
    void freestyleUnstableIsWorried(JenkinsRule j) throws Exception {
        FreeStyleBuild build = runFreestyle(j, new UnstableBuilder(), Result.UNSTABLE);
        assertEquals("worried", build.getAction(EmotionalJenkinsAction.class).getMood());
    }

    @Test
    void freestyleFailureIsAngry(JenkinsRule j) throws Exception {
        FreeStyleBuild build = runFreestyle(j, new FailureBuilder(), Result.FAILURE);
        assertEquals("angry", build.getAction(EmotionalJenkinsAction.class).getMood());
    }

    @Test
    void configRoundTrip(JenkinsRule j) throws Exception {
        FreeStyleProject p = j.createFreeStyleProject();
        p.getPublishersList().add(new EmotionalJenkinsPublisher());
        j.configRoundtrip(p);
        assertInstanceOf(EmotionalJenkinsPublisher.class, p.getPublishersList().get(0));
    }

    @Test
    void declarativePipelinePostAlwaysReflectsFinalResult(JenkinsRule j) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class, "declarative");
        p.setDefinition(new CpsFlowDefinition("""
                pipeline {
                  agent none
                  stages {
                    stage('Test') { steps { error 'boom' } }
                  }
                  post { always { emotionalJenkins() } }
                }
                """, true));
        WorkflowRun run = j.buildAndAssertStatus(Result.FAILURE, p);
        assertEquals("angry", run.getAction(EmotionalJenkinsAction.class).getMood());
    }

    @Test
    void abortedPipelineIsDisappointed(JenkinsRule j) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class, "aborted");
        p.setDefinition(new CpsFlowDefinition("currentBuild.result = 'ABORTED'\nemotionalJenkins()", true));
        WorkflowRun run = j.buildAndAssertStatus(Result.ABORTED, p);
        EmotionalJenkinsAction action = run.getAction(EmotionalJenkinsAction.class);
        assertEquals("disappointed", action.getMood());
        assertEquals("disappointed-jenkins.png", action.getImageFileName());
    }

    @Test
    void everyResultMapsToAMood() {
        assertEquals(EmotionalJenkinsAction.Mood.HAPPY, EmotionalJenkinsAction.Mood.of(null));
        assertEquals(EmotionalJenkinsAction.Mood.HAPPY, EmotionalJenkinsAction.Mood.of(Result.SUCCESS));
        assertEquals(EmotionalJenkinsAction.Mood.WORRIED, EmotionalJenkinsAction.Mood.of(Result.UNSTABLE));
        assertEquals(EmotionalJenkinsAction.Mood.ANGRY, EmotionalJenkinsAction.Mood.of(Result.FAILURE));
        assertEquals(EmotionalJenkinsAction.Mood.DISAPPOINTED, EmotionalJenkinsAction.Mood.of(Result.ABORTED));
        assertEquals(EmotionalJenkinsAction.Mood.DISAPPOINTED, EmotionalJenkinsAction.Mood.of(Result.NOT_BUILT));
    }

    @Test
    void scriptedPipelineUnstableIsWorried(JenkinsRule j) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class, "scripted");
        p.setDefinition(new CpsFlowDefinition("unstable 'flaky'\nemotionalJenkins()", true));
        WorkflowRun run = j.buildAndAssertStatus(Result.UNSTABLE, p);
        assertEquals("worried", run.getAction(EmotionalJenkinsAction.class).getMood());
    }

    @Test
    void buildAndJobPagesShowMood(JenkinsRule j) throws Exception {
        FreeStyleBuild build = runFreestyle(j, new FailureBuilder(), Result.FAILURE);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.getOptions().setThrowExceptionOnFailingStatusCode(false);
            HtmlPage buildPage = wc.getPage(build);
            assertMarker(buildPage);
            HtmlPage jobPage = wc.getPage(build.getParent());
            assertMarker(jobPage);
        }
    }

    @Test
    void jobPageShowsRecentMoodHistory(JenkinsRule j) throws Exception {
        FreeStyleProject job = j.createFreeStyleProject();
        job.getPublishersList().add(new EmotionalJenkinsPublisher());
        for (int i = 0; i < 4; i++) {
            j.buildAndAssertSuccess(job);
        }
        job.getPublishersList().clear();
        j.buildAndAssertSuccess(job);
        job.getPublishersList().add(new EmotionalJenkinsPublisher());
        job.getBuildersList().add(new FailureBuilder());
        FreeStyleBuild failed = j.buildAndAssertStatus(Result.FAILURE, job);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(job);
            var history = page.querySelectorAll("#side-panel .emotional-jenkins-history a");
            assertEquals(4, history.size());
            int[] numbers = {6, 4, 3, 2};
            for (int i = 0; i < numbers.length; i++) {
                HtmlAnchor link = (HtmlAnchor) history.get(i);
                HtmlImage image = link.querySelector("img");
                assertTrue(link.getHrefAttribute().endsWith(job.getUrl() + numbers[i] + "/"));
                String alt = "Build #" + numbers[i] + ": "
                        + (i == 0 ? "Mr. Jenkins is angry (build failed)" : "Mr. Jenkins is happy (build successful)");
                assertEquals(alt, image.getAltAttribute());
                assertEquals(alt, image.getAttribute("title"));
                assertEquals("#" + numbers[i], link.getTextContent().trim());
            }
            assertNull(wc.getPage(failed).querySelector(".emotional-jenkins-history"));
            job.getPublishersList().clear();
            job.getBuildersList().clear();
            j.buildAndAssertSuccess(job);
            page = wc.getPage(job);
            assertNull(page.querySelector(".emotional-jenkins"));
            assertEquals(
                    3,
                    page.querySelectorAll("#side-panel .emotional-jenkins-history a")
                            .size());
        }
    }

    private static void assertMarker(HtmlPage page) {
        var marker = page.querySelector(".emotional-jenkins");
        assertNotNull(marker, "mood marker missing on " + page.getUrl());
        assertEquals(1, page.querySelectorAll(".emotional-jenkins").size(), "exactly one marker on " + page.getUrl());
        assertEquals("angry", marker.getAttributes().getNamedItem("data-mood").getNodeValue());
        assertTrue(marker.getAttributes()
                .getNamedItem("data-image")
                .getNodeValue()
                .endsWith("/plugin/emotional-jenkins-plugin/images/angry-jenkins.png"));
    }

    private static FreeStyleBuild runFreestyle(JenkinsRule j, Builder builder, Result expected) throws Exception {
        FreeStyleProject p = j.createFreeStyleProject();
        if (builder != null) {
            p.getBuildersList().add(builder);
        }
        p.getPublishersList().add(new EmotionalJenkinsPublisher());
        return j.buildAndAssertStatus(expected, p);
    }

    @Test
    void globalOptionIsOptInAndNeverDuplicatesThePublisher(JenkinsRule j) throws Exception {
        var job = j.createFreeStyleProject();
        var config = jenkins.model.GlobalConfiguration.all().get(EmotionalJenkinsConfiguration.class);
        assertEquals(
                0,
                j.buildAndAssertSuccess(job)
                        .getActions(EmotionalJenkinsAction.class)
                        .size());
        var yaml = j.jenkins.getRootDir().toPath().resolve("settings.yaml");
        java.nio.file.Files.writeString(yaml, "unclassified:\n  emotionalJenkins:\n    enabled: true\n");
        io.jenkins.plugins.casc.ConfigurationAsCode.get().configure(yaml.toString());
        assertTrue(config.isEnabled());
        j.configRoundtrip();
        assertTrue(config.isEnabled());
        assertEquals(
                1,
                j.buildAndAssertSuccess(job)
                        .getActions(EmotionalJenkinsAction.class)
                        .size());
        job.getPublishersList().add(new EmotionalJenkinsPublisher());
        assertEquals(
                1,
                j.buildAndAssertSuccess(job)
                        .getActions(EmotionalJenkinsAction.class)
                        .size());

        config.setEnabled(false);
        j.configRoundtrip();
        assertEquals(
                0,
                j.buildAndAssertSuccess(j.createFreeStyleProject())
                        .getActions(EmotionalJenkinsAction.class)
                        .size());
    }

    @Test
    void globalOptionWorksWithAndWithoutPipelineStep(JenkinsRule j) throws Exception {
        var config = jenkins.model.GlobalConfiguration.all().get(EmotionalJenkinsConfiguration.class);
        config.setEnabled(true);
        WorkflowJob job = j.createProject(WorkflowJob.class, "global");
        job.setDefinition(new CpsFlowDefinition("echo 'hello'", true));
        assertEquals(
                1,
                j.buildAndAssertSuccess(job)
                        .getActions(EmotionalJenkinsAction.class)
                        .size());
        job.setDefinition(new CpsFlowDefinition("emotionalJenkins()", true));
        assertEquals(
                1,
                j.buildAndAssertSuccess(job)
                        .getActions(EmotionalJenkinsAction.class)
                        .size());
    }
}
