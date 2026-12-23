package org.jenkinsci.plugins.emotional_jenkins;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import hudson.Launcher;
import hudson.model.AbstractBuild;
import hudson.model.BuildListener;
import hudson.model.FreeStyleBuild;
import hudson.model.FreeStyleProject;
import hudson.model.Result;
import hudson.model.queue.QueueTaskFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import org.htmlunit.html.HtmlImage;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.TestBuilder;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

/** Mr. Jenkins is nervous while a build is running, and reacts to the result once it has finished. */
@WithJenkins
class NervousMoodTest {

    @Test
    void runningFreestyleBuildIsNervousThenHappy(JenkinsRule j) throws Exception {
        assertNervousWhileRunningThen(j, false, Result.SUCCESS, "happy");
    }

    @Test
    void runningFreestyleBuildIsNervousThenAngry(JenkinsRule j) throws Exception {
        assertNervousWhileRunningThen(j, true, Result.FAILURE, "angry");
    }

    @Test
    void runningPipelineIsNervousThenDisappointedWhenAborted(JenkinsRule j) throws Exception {
        WorkflowJob p = j.createProject(WorkflowJob.class, "running-pipeline");
        p.setDefinition(new CpsFlowDefinition("emotionalJenkins()\nsleep 600", true));
        WorkflowRun run = p.scheduleBuild2(0).waitForStart();
        EmotionalJenkinsAction action = waitForAction(run);
        assertTrue(run.isBuilding());
        assertEquals("nervous", action.getMood());
        assertEquals("nervous-jenkins.png", action.getImageFileName());

        run.doStop();
        j.waitForCompletion(run);
        j.assertBuildStatus(Result.ABORTED, run);
        assertEquals("disappointed", action.getMood());
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            HtmlPage page = wc.getPage(run);
            assertMarker(page, "disappointed");
            assertImage(page, "disappointed");
        }
    }

    private static void assertNervousWhileRunningThen(JenkinsRule j, boolean fail, Result expected, String finalMood)
            throws Exception {
        BlockingBuilder blocker = new BlockingBuilder(fail);
        FreeStyleProject p = j.createFreeStyleProject();
        p.getBuildersList().add(blocker);
        p.getPublishersList().add(new EmotionalJenkinsPublisher());

        QueueTaskFuture<FreeStyleBuild> future = p.scheduleBuild2(0);
        FreeStyleBuild build;
        try (JenkinsRule.WebClient buildClient = j.createWebClient();
                JenkinsRule.WebClient jobClient = j.createWebClient()) {
            build = future.waitForStart();
            assertTrue(blocker.entered.await(60, TimeUnit.SECONDS), "the build did not reach its build step");

            EmotionalJenkinsAction action = build.getAction(EmotionalJenkinsAction.class);
            assertNotNull(action, "the action is attached when the build starts");
            assertEquals("nervous", action.getMood());
            assertEquals("nervous-jenkins.png", action.getImageFileName());
            buildClient.getOptions().setThrowExceptionOnFailingStatusCode(false);
            jobClient.getOptions().setThrowExceptionOnFailingStatusCode(false);
            HtmlPage buildPage = buildClient.getPage(build);
            HtmlPage jobPage = jobClient.getPage(p);
            assertMarker(buildPage, "nervous");
            assertMarker(jobPage, "nervous");
            assertImage(buildPage, "nervous");
            assertImage(jobPage, "nervous");

            blocker.release.countDown();
            j.assertBuildStatus(expected, future.get(60, TimeUnit.SECONDS));
            assertEquals(finalMood, action.getMood());
            assertImage(buildPage, finalMood);
            assertImage(jobPage, finalMood);
        } finally {
            blocker.release.countDown();
        }

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            wc.getOptions().setThrowExceptionOnFailingStatusCode(false);
            assertMarker(wc.getPage(build), finalMood);
            assertMarker(wc.getPage(p), finalMood);
        }
    }

    private static EmotionalJenkinsAction waitForAction(WorkflowRun run) throws InterruptedException {
        for (int i = 0; i < 600; i++) {
            EmotionalJenkinsAction action = run.getAction(EmotionalJenkinsAction.class);
            if (action != null) {
                return action;
            }
            Thread.sleep(100);
        }
        throw new AssertionError("the emotionalJenkins() step did not run");
    }

    private static String expectedAlt(String mood) {
        return switch (mood) {
            case "nervous" -> "Mr. Jenkins is nervous (build in progress)";
            case "happy" -> "Mr. Jenkins is happy (build successful)";
            case "relieved" -> "Mr. Jenkins is relieved (build recovered after a failure)";
            case "worried" -> "Mr. Jenkins is worried (unstable build)";
            case "angry" -> "Mr. Jenkins is angry (build failed)";
            case "furious" -> "Mr. Jenkins is furious (at least three consecutive failures)";
            case "disappointed" -> "Mr. Jenkins is disappointed (build aborted or not built)";
            default -> throw new IllegalArgumentException(mood);
        };
    }

    static void assertImage(HtmlPage page, String mood) {
        HtmlImage image = page.querySelector(".emotional-jenkins-figure");
        assertNotNull(image, "mood image missing on " + page.getUrl());
        String alt = expectedAlt(mood);
        for (int i = 0; i < 20 && !alt.equals(image.getAltAttribute()); i++) {
            page.getWebClient().waitForBackgroundJavaScript(500);
        }
        assertEquals(alt, image.getAltAttribute());
        assertEquals(alt, image.getAttribute("title"));
        assertTrue(image.getSrcAttribute().endsWith("/images/" + mood + "-jenkins.png"));
    }

    static void assertMarker(HtmlPage page, String mood) {
        var marker = page.querySelector(".emotional-jenkins");
        assertNotNull(marker, "mood marker missing on " + page.getUrl());
        assertEquals(
                expectedAlt(mood),
                marker.getAttributes().getNamedItem("data-alt-text").getNodeValue());
        assertEquals(mood, marker.getAttributes().getNamedItem("data-mood").getNodeValue());
        assertTrue(marker.getAttributes()
                .getNamedItem("data-image")
                .getNodeValue()
                .endsWith("/plugin/emotional-jenkins-plugin/images/" + mood + "-jenkins.png"));
    }

    /** Waits in the build step until the test releases it, then succeeds or fails. */
    private static final class BlockingBuilder extends TestBuilder {
        final transient CountDownLatch entered = new CountDownLatch(1);
        final transient CountDownLatch release = new CountDownLatch(1);
        private final boolean fail;

        BlockingBuilder(boolean fail) {
            this.fail = fail;
        }

        @Override
        public boolean perform(AbstractBuild<?, ?> build, Launcher launcher, BuildListener listener)
                throws InterruptedException {
            entered.countDown();
            release.await();
            return !fail;
        }
    }
}
