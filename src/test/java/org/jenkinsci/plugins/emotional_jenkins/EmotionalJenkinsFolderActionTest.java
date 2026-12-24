package org.jenkinsci.plugins.emotional_jenkins;

import static org.jenkinsci.plugins.emotional_jenkins.NervousMoodTest.assertImage;
import static org.junit.jupiter.api.Assertions.assertNull;

import hudson.model.Item;
import hudson.model.Result;
import hudson.scm.NullSCM;
import java.util.List;
import jenkins.branch.Branch;
import jenkins.branch.BranchSource;
import jenkins.branch.OrganizationFolder;
import jenkins.model.Jenkins;
import jenkins.scm.api.SCMHead;
import jenkins.scm.impl.SingleSCMNavigator;
import jenkins.scm.impl.SingleSCMSource;
import org.htmlunit.html.HtmlPage;
import org.jenkinsci.plugins.workflow.cps.CpsFlowDefinition;
import org.jenkinsci.plugins.workflow.job.WorkflowJob;
import org.jenkinsci.plugins.workflow.job.WorkflowRun;
import org.jenkinsci.plugins.workflow.multibranch.WorkflowMultiBranchProject;
import org.jenkinsci.plugins.workflow.multibranch.WorkflowMultiBranchProjectFactory;
import org.junit.jupiter.api.Test;
import org.jvnet.hudson.test.JenkinsRule;
import org.jvnet.hudson.test.MockAuthorizationStrategy;
import org.jvnet.hudson.test.junit.jupiter.WithJenkins;

@WithJenkins
class EmotionalJenkinsFolderActionTest {

    private static final String MOOD_STEP = "emotionalJenkins()\n";

    @Test
    void showsWorstMoodAcrossBranchesAndRepositories(JenkinsRule j) throws Exception {
        OrganizationFolder organization = j.jenkins.createProject(OrganizationFolder.class, "organization");
        organization.getNavigators().add(new SingleSCMNavigator("test", List.of()));
        organization.getProjectFactories().add(new WorkflowMultiBranchProjectFactory());

        WorkflowMultiBranchProject first = project(organization, "first");
        WorkflowJob happy = branch(first, "happy", MOOD_STEP);
        j.buildAndAssertSuccess(happy);
        WorkflowJob angry = branch(first, "angry", MOOD_STEP + "error 'failed'");
        j.buildAndAssertStatus(Result.FAILURE, angry);
        angry.setDefinition(new CpsFlowDefinition("echo 'skip the mood step'", true));
        j.buildAndAssertSuccess(angry);

        WorkflowMultiBranchProject second = project(organization, "second");
        WorkflowJob plain = branch(second, "plain", "error 'no mood'");
        j.buildAndAssertStatus(Result.FAILURE, plain);
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertImage(wc.getPage(first), "angry");
            assertImage(wc.getPage(organization), "angry");
            assertNull(wc.<HtmlPage>getPage(second).querySelector(".emotional-jenkins"));
        }

        WorkflowJob furious = branch(second, "furious", MOOD_STEP + "error 'failed'");
        for (int i = 0; i < 3; i++) {
            j.buildAndAssertStatus(Result.FAILURE, furious);
        }
        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertImage(wc.getPage(second), "furious");
            assertImage(wc.getPage(organization), "furious");
        }
    }

    @Test
    void ranksRunningAndRecoveredBranches(JenkinsRule j) throws Exception {
        WorkflowMultiBranchProject project = j.jenkins.createProject(WorkflowMultiBranchProject.class, "project");
        WorkflowJob recovered = branch(project, "recovered", MOOD_STEP + "error 'failed'");
        j.buildAndAssertStatus(Result.FAILURE, recovered);
        recovered.setDefinition(new CpsFlowDefinition(MOOD_STEP, true));
        j.buildAndAssertSuccess(recovered);

        try (JenkinsRule.WebClient wc = j.createWebClient()) {
            assertImage(wc.getPage(project), "relieved");
            j.buildAndAssertSuccess(branch(project, "happy", MOOD_STEP));
            assertImage(wc.getPage(project), "happy");

            WorkflowJob running = branch(project, "running", MOOD_STEP + "sleep 600");
            WorkflowRun run = running.scheduleBuild2(0).waitForStart();
            try {
                j.waitForMessage("[Pipeline] sleep", run);
                assertImage(wc.getPage(project), "nervous");
            } finally {
                run.doStop();
                j.waitForCompletion(run);
            }

            assertImage(wc.getPage(project), "disappointed");
            j.buildAndAssertStatus(Result.UNSTABLE, branch(project, "unstable", MOOD_STEP + "unstable 'flaky'"));
            assertImage(wc.getPage(project), "worried");
        }
    }

    @Test
    void ignoresBranchesTheViewerCannotRead(JenkinsRule j) throws Exception {
        WorkflowMultiBranchProject project = j.jenkins.createProject(WorkflowMultiBranchProject.class, "project");
        WorkflowJob happy = branch(project, "happy", MOOD_STEP);
        j.buildAndAssertSuccess(happy);
        WorkflowJob angry = branch(project, "private", MOOD_STEP + "error 'failed'");
        j.buildAndAssertStatus(Result.FAILURE, angry);

        j.jenkins.setSecurityRealm(j.createDummySecurityRealm());
        j.jenkins.setAuthorizationStrategy(new MockAuthorizationStrategy()
                .grant(Jenkins.ADMINISTER)
                .everywhere()
                .to("admin")
                .grant(Jenkins.READ)
                .onRoot()
                .to("reader")
                .grant(Item.READ)
                .onItems(project, happy)
                .to("reader"));

        try (JenkinsRule.WebClient admin = j.createWebClient();
                JenkinsRule.WebClient reader = j.createWebClient()) {
            assertImage(admin.login("admin").getPage(project), "angry");
            assertImage(reader.login("reader").getPage(project), "happy");
        }
    }

    private static WorkflowMultiBranchProject project(OrganizationFolder parent, String name) throws Exception {
        WorkflowMultiBranchProject project = new WorkflowMultiBranchProject(parent, name);
        project.onCreatedFromScratch();
        project.save();
        parent.addLoadedChild(project, name);
        return project;
    }

    private static WorkflowJob branch(WorkflowMultiBranchProject parent, String name, String script) throws Exception {
        if (parent.getSourcesList().isEmpty()) {
            parent.getSourcesList().add(new BranchSource(new SingleSCMSource("test", new NullSCM()).withId("source")));
        }
        WorkflowJob job = parent.getProjectFactory()
                .newInstance(new Branch("source", new SCMHead(name), new NullSCM(), List.of()));
        job.onCreatedFromScratch();
        job.setDefinition(new CpsFlowDefinition(script, true));
        parent.addLoadedChild(job, name);
        return job;
    }
}
