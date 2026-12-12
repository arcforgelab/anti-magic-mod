# Build and release Anti Magick

## Local verification

Use Java 21, the Gradle 8.13 wrapper, Bash and Python 3.11 or later. No third-party Python packages are needed. Start in the repository root.

| Command | Result |
| --- | --- |
| `./gradlew --no-parallel packageRelease` | Stage public files in `build/release/`. |
| `scripts/verify.sh` | Run Core and four compatibility servers, check the distribution and simulate publication with local test doubles. |
| `python3 scripts/publish.py --plan` | Validate notes, checksums, versions and project selection offline. |
| `python3 scripts/prepare-compat.py extra --local-mods dev-materials/mods` | Add local Etherology 1.0.0 and Twilight Forest 4.8.3345 to the extended fixture. Run `./gradlew --configure-on-demand -PcompatTest=extra :testmod:runGameTestServer` afterwards. |

The game servers run in disposable directories below `build`. The preparation script replaces their staged JARs. It downloads only the selected dependencies from [the lock file](../testmod/mods.lock.json) and checks SHA-512. The full energy matrix is a separate [optional verification](energy-converter-qa.md) because one upstream dependency uses a rolling snapshot.

The Core manifest must contain `AntiMagick-Edition: public`. The packager checks module IDs, versions, Core requirements, class names, mixins, icons, model resources, translations and hashes. Test fixtures and server-only code are excluded. Never upload a complete Gradle output directory.

## Automatic releases

1. Update `mod_version` and add `docs/releases/<version>.md`. Update `addon_version` when add-ons change and set `addon_core_version_range` to the compatible Core API. Keep the inventory and lock file in sync.
2. Push the branch and review the **Verify and release** results. Branches and pull requests produce test artifacts only. The GitLab mirror also verifies the public distribution.
3. A version increase merged into upstream `main` triggers GitHub publication. It downloads the artifact from that specific run. A separate write-enabled job checks the main commit, creates a draft, compares every uploaded SHA-256, publishes the draft, then checks the tag and published files. A conflicting tag or file stops the job.
4. To resume an interrupted publish, dispatch the workflow on the same main commit. A matching draft can resume. A published tag is never moved. Use a new version for corrections.

## Optional destinations

Store tokens in Actions secrets. Use repository variables for project IDs. Keep publishing credentials out of pull requests.

| Destination | Configuration and limits |
| --- | --- |
| GitHub Releases | Uses the built-in per-job token. The repository must allow the release job to write contents. |
| GitHub Wiki | Initialize the wiki once. After verification, changes to `wiki/` or its publishing workflow sync using the job's temporary GitHub token with `contents: write`. The job verifies the remote commit and every tracked page, preserving unrelated pages. No personal token is required. |
| Modrinth | `MODRINTH_TOKEN` enables the ten known projects. Optional project IDs are `MR_IRON`, `MR_CC`, `MR_ORIGINS` and `MR_ETHEROLOGY`. An existing version must match the SHA-512 of the local JAR. Origins implementations are alternatives. |
| CurseForge | Set `CURSEFORGE_PROJECT_ID` and `CURSEFORGE_TOKEN` together for Core. Upload runs once on new GitHub publication. A retry skips this step to avoid duplicate uploads. Inspect CurseForge before any recovery. |

The workflow does not create project listings or publish mod dependencies. The public distribution contains one Core, 13 separate optional modules and `SHA256SUMS`.

### First publication of new add-ons

After creating the project pages, set the four `MR_*` variables above to their project IDs. Run **Publish new Modrinth add-ons** from `main` to publish Iron’s Spells, CC: Tweaked, Origins and Etherology from the existing GitHub release. The workflow checks the tag, release notes, artifact inventory and file hashes. It has read-only GitHub access. Reruns verify previously uploaded files and skip matching versions.

Private drafts require read access to projects and versions during verification. The workflow can use a separate temporary `MODRINTH_READ_TOKEN` for these GET requests. Only `MODRINTH_TOKEN` creates versions. Remove the temporary secret after verification. Subsequent releases use the normal **Verify and release** workflow.
