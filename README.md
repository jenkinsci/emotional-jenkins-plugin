# Emotional Jenkins plugin

[![Jenkins Plugin](https://img.shields.io/jenkins/plugin/v/emotional-jenkins-plugin?label=Jenkins%20Plugin)](https://plugins.jenkins.io/emotional-jenkins-plugin/)
[![GitHub release](https://img.shields.io/github/release/jenkinsci/emotional-jenkins-plugin.svg?label=changelog)](https://github.com/jenkinsci/emotional-jenkins-plugin/releases/latest)
[![Jenkins Plugin Installs](https://img.shields.io/jenkins/plugin/i/emotional-jenkins-plugin?color=blue)](https://plugins.jenkins.io/emotional-jenkins-plugin/)
[![License](https://img.shields.io/github/license/jenkinsci/emotional-jenkins-plugin)](LICENSE.txt)

<a href="https://jenkins.io">
    <img width="400" src="https://www.jenkins.io/images/jenkins-logo-title-dark.svg" alt="Jenkins logo">
</a>

## What it is

Mr. Jenkins has feelings too.

This plugin lets him show them: after every build, Mr. Jenkins appears in the side panel and reacts to the result.
He is nervous while the build is running, happy when it succeeds, worried when it is unstable, angry when it fails,
and disappointed when it is aborted.
He gets furious after repeated failures and is relieved when a failing job succeeds again.

<p>
  <img src="src/main/webapp/images/nervous-jenkins.png" width="120" alt="Nervous Mr. Jenkins">
  <img src="src/main/webapp/images/happy-jenkins.png" width="120" alt="Happy Mr. Jenkins">
  <img src="src/main/webapp/images/relieved-jenkins.png" width="120" alt="Relieved Mr. Jenkins">
  <img src="src/main/webapp/images/worried-jenkins.png" width="120" alt="Worried Mr. Jenkins">
  <img src="src/main/webapp/images/angry-jenkins.png" width="120" alt="Angry Mr. Jenkins">
  <img src="src/main/webapp/images/furious-jenkins.png" width="120" alt="Furious Mr. Jenkins">
  <img src="src/main/webapp/images/disappointed-jenkins.png" width="120" alt="Disappointed Mr. Jenkins">
</p>

It works with Freestyle jobs and with Declarative and Scripted Pipelines.

## Table of Contents

- [Download & Installation](#download--installation)
- [Usage](#usage)
  - [Show Mr. Jenkins on every build](#show-mr-jenkins-on-every-build)
  - [Freestyle jobs](#freestyle-jobs)
  - [Pipeline jobs](#pipeline-jobs)
  - [Job DSL and Configuration as Code](#job-dsl-and-configuration-as-code)
- [Moods](#moods)
- [Screenshots](#screenshots)
  - [Dark theme](#dark-theme)
- [Requirements](#requirements)
- [Release Notes](#release-notes)
- [Contributing](#contributing)
- [Credits](#credits)
- [Maintainers](#maintainers)
- [License](#license)

## Download & Installation

Install the plugin from the Jenkins Plugin Manager (_Manage Jenkins > Plugins > Available plugins_, search for **Emotional Jenkins**),
or download the [latest .hpi](https://updates.jenkins.io/latest/emotional-jenkins-plugin.hpi) and upload it via _Manage Jenkins > Plugins > Advanced settings_.

## Usage

### Show Mr. Jenkins on every build

In **Manage Jenkins > System > Emotional Jenkins**, select **Show Mr. Jenkins on every build**.
This is off by default. It applies when a build starts. Existing job settings and the
Pipeline step still work and do not add a second image.

With Jenkins Configuration as Code:

```yaml
unclassified:
  emotionalJenkins:
    enabled: true
```

### Freestyle jobs

1. Open the job's configuration page.
2. In **Post-build Actions**, click **Add post-build action** and select **Emotional Jenkins**.
3. Save, then run a build. Mr. Jenkins appears in the side panel of the build page and the job page.
   He is nervous while the build is running and reacts automatically when it finishes.

![The Emotional Jenkins post-build action](docs/images/freestyle-post-build-action.png)

### Pipeline jobs

Add the `emotionalJenkins()` step to your Jenkinsfile. In a Declarative Pipeline, put it in `post { always { ... } }`
so it runs whatever the outcome:

```groovy
pipeline {
    agent any
    stages {
        stage('Build') {
            steps {
                sh './gradlew build'
            }
        }
        stage('Test') {
            steps {
                sh './gradlew test'
            }
        }
    }
    post {
        always {
            emotionalJenkins()
        }
    }
}
```

In a Scripted Pipeline, call it at the end, using `try`/`finally` so it also runs when the build fails:

```groovy
node {
    try {
        stage('Build') {
            sh 'make'
        }
    } finally {
        emotionalJenkins()
    }
}
```

Good to know:

- Mr. Jenkins shows the **final** result of the build, even though the step runs before the build has finished.
  A build that fails after the step was called still makes him angry or furious.
- The step does not need an agent or a workspace, so it also works with `agent none`.
- On the job page, Mr. Jenkins shows the mood of the last completed build that used the plugin, or is nervous while
  a build that already ran the step is still running.

### Job DSL and Configuration as Code

With [Job DSL](https://plugins.jenkins.io/job-dsl/), add the `emotionalJenkins()` publisher to a freestyle job:

```groovy
freeStyleJob('my-app') {
    publishers {
        emotionalJenkins()
    }
}
```

[Configuration as Code](https://plugins.jenkins.io/configuration-as-code/) creates jobs through Job DSL scripts, so the same snippet works in its `jobs:` section:

```yaml
jobs:
  - script: >
      freeStyleJob('my-app') {
        publishers {
          emotionalJenkins()
        }
      }
```

For Pipeline jobs created this way, call the `emotionalJenkins()` step in the Jenkinsfile, as shown above.

## Moods

Only completed builds of the same job count towards a streak.

| Build result                     | Mood         | Mr. Jenkins |
|----------------------------------|--------------|-------------|
| Still running                    | Nervous      | <img src="src/main/webapp/images/nervous-jenkins.png" width="80" alt="Nervous Mr. Jenkins"> |
| Success right after a failure    | Relieved     | <img src="src/main/webapp/images/relieved-jenkins.png" width="80" alt="Relieved Mr. Jenkins"> |
| Other successes                  | Happy        | <img src="src/main/webapp/images/happy-jenkins.png" width="80" alt="Happy Mr. Jenkins"> |
| Unstable                         | Worried      | <img src="src/main/webapp/images/worried-jenkins.png" width="80" alt="Worried Mr. Jenkins"> |
| First or second failure in a row | Angry        | <img src="src/main/webapp/images/angry-jenkins.png" width="80" alt="Angry Mr. Jenkins"> |
| Third or later failure in a row  | Furious      | <img src="src/main/webapp/images/furious-jenkins.png" width="80" alt="Furious Mr. Jenkins"> |
| Aborted / not built              | Disappointed | <img src="src/main/webapp/images/disappointed-jenkins.png" width="80" alt="Disappointed Mr. Jenkins"> |

On Multibranch Pipelines and organization folders, Mr. Jenkins shows the worst mood among visible branches,
using the latest build with a mood from each branch's 20 most recent builds.
The priority is Furious, Angry, Worried, Disappointed, Nervous, Happy, then Relieved.
Refresh the folder page to see changes.

## Screenshots

These screenshots come from Declarative Pipelines that use `emotionalJenkins()` in `post { always { ... } }`.

| Success | Unstable |
|---------|----------|
| ![Successful build: Mr. Jenkins is happy](docs/images/build-success.png) | ![Unstable build: Mr. Jenkins is worried](docs/images/build-unstable.png) |
| **Failure** | **Aborted** |
| ![Failed build: Mr. Jenkins is angry](docs/images/build-failure.png) | ![Aborted build: Mr. Jenkins is disappointed](docs/images/build-aborted.png) |

Mr. Jenkins also appears on the job page, showing the mood of the latest build:

![Job page of a failing pipeline with an angry Mr. Jenkins](docs/images/job-page.png)

### Dark theme

The mood images have transparent backgrounds, so Mr. Jenkins also looks right with the
[Dark Theme](https://plugins.jenkins.io/dark-theme/):

| Success | Unstable |
|---------|----------|
| ![Successful build in the dark theme](docs/images/build-success-dark.png) | ![Unstable build in the dark theme](docs/images/build-unstable-dark.png) |
| **Failure** | **Aborted** |
| ![Failed build in the dark theme](docs/images/build-failure-dark.png) | ![Aborted build in the dark theme](docs/images/build-aborted-dark.png) |

## Requirements

- Jenkins 2.580.2 or newer
- Java 21 or newer

## Release Notes

See [GitHub Releases](https://github.com/jenkinsci/emotional-jenkins-plugin/releases).

## Contributing

Contributions are welcome! See [CONTRIBUTING.md](CONTRIBUTING.md) for details.

To try your changes locally, run:

```shell
mvn hpi:run
```

and open <http://localhost:8080/jenkins/>. Run the full test suite with `mvn clean verify`.

## Credits

* Originally created by [Masanobu Imai](https://github.com/masanobuimai).
* The mood images are based on the plugin's original artwork and the [Jenkins logo](https://www.jenkins.io/artwork/) by Charles Lowell and Frontside, licensed under [CC BY-SA 3.0](https://creativecommons.org/licenses/by-sa/3.0/).
* Inspiration for the [Chuck Norris plugin](https://plugins.jenkins.io/chucknorris/).

## Maintainers

This plugin is actively maintained. Co-contributors and feedback are welcome — please open an [issue](https://github.com/jenkinsci/emotional-jenkins-plugin/issues) or pull request.

## License

This project is licensed under the [MIT License](LICENSE.txt).

---

[Jenkins community](https://www.jenkins.io/participate/) • [Report a bug](https://github.com/jenkinsci/emotional-jenkins-plugin/issues)
