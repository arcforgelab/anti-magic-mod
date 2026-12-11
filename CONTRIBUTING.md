# Contributing

## Before Opening an Issue

- Confirm the issue occurs with the latest release.
- Include the Minecraft version, NeoForge version, Anti Magick version, and relevant modpack mods.
- Remove secrets and addresses from `latest.log` or `debug.log` before sharing it for crashes and networking problems.

## Development Setup

Use Java 21, Python 3.11+ and the included Gradle wrapper.

```bash
scripts/verify.sh
```

Keep changes focused. Add a reproduction scenario for suppression behaviour and explain whether it affects client, dedicated server, or both.

## Pull Requests

- Branch from `main`.
- Run `scripts/verify.sh` before opening the pull request.
- Update `CHANGELOG.md` for user-visible behaviour.
- Do not include generated `build/`, `run/`, or local IDE files.

By contributing, you agree that your contribution is licensed under the [MIT License](LICENSE).
