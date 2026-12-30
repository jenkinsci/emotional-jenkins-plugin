# Contributing

Thanks for your interest in contributing to this plugin.

## How to contribute

- Fork the repository and create a feature branch
- Keep changes focused and easy to review
- Run tests locally before opening a PR
- Open a pull request with a clear description

## Development

```bash
mvn -ntp clean verify
```

## Checking mood images with increased contrast

When changing the artwork or side panel, open a build with Emotional Jenkins enabled.
In Chrome DevTools, open **Rendering** and set **Emulate CSS media feature
prefers-contrast** to **more**. Reload the build page. In the console,
`matchMedia("(prefers-contrast: more)").matches` should return `true`.
Check any installed high-contrast theme separately.

Check the running build (nervous), success (happy), recovery after failure
(relieved), unstable build (worried), failure (angry), three consecutive
failures (furious) and an aborted build (disappointed).

- Check that the expression and outline are visible against the panel.
- Inspect the image in the accessibility tree. Its name should explain the
  build result, including the difference between success and recovery.
- Narrow the window and try 200% and 400% browser zoom. Where the side panel
  is visible, the image should keep its proportions, fit inside the panel
  and leave the navigation links usable.

## Code of Conduct

Please follow the Jenkins community standards and be respectful in all interactions.
