# Contributing

## Local checks

Needs Python 3, JDK 17+, Android platform 35 and build-tools 35.0.0, with `JAVA_HOME` and `ANDROID_HOME` (or `ANDROID_SDK_ROOT`) set.

```powershell
python tools\test.py
python tools\build.py --android-platform 35 --android-build-tools 35.0.0
python tools\verify_package.py
git diff --check
```

Tests compile the production sources against the official SDK, then exercise the Android-independent model, controller and package contracts. They don't render Android Views. On Windows, two upstream asset tests can skip because of filename/symlink limits; run CI on Linux before a release.

## Rules

- Keep the plugin ID and persisted setting keys and choices stable.
- Use only supported KS manifest controls. Row editors allow at most 32 fields and no group headings; a `group` on a row field is rejected.
- Keep the SDK/tool attribution and Apache license when updating the pinned SDK.
- Crop or redact screenshots of real household values, names, credentials and unrelated UI. Don't commit device settings, helper exports, tokens, recordings or private validation artifacts. Use simulated values in public docs.

## Release checklist

Publishing needs explicit authorization. Local build commands never tag, push or publish.

1. Review the [device acceptance checks](docs/reference.md#on-device-acceptance-checks) and record coverage and gaps: native settings and Remote Admin, all three scopes, both styles and inheritance, progress, screen-off and resume, reduced motion.
2. Update the manifest version and changelog, run the checks above, and commit reviewed source and docs with no private artifacts. The release README is read from the tagged commit.
3. Push and wait for **Build and test** to pass on Linux. For a candidate, publish a unique tag such as `v0.1.3-rc.1` as a **prerelease**, not latest, and verify its workflow and assets. Update the stable README, manifest and changelog, then tag `v0.1.3` as a **stable**, latest release. Never move a published tag. KS's installer ignores drafts and prereleases; test candidates with a downloaded ZIP in Developer Tools.
4. The **Release** workflow tests the tagged source, builds with the tag's version (`v` optional), and uses `${{ github.token }}` to attach `kiosk-satellite-plugin.json`, `ks-live-notifications-<version>.zip` and `ks-live-notifications-<version>.zip.sha256`.
5. Confirm all three assets were uploaded by **github-actions[bot]**. KS rejects manual or personal-token uploads. The standalone manifest must be byte-identical to the packaged one, and the checksum must name that ZIP. Don't upload `kiosk-plugin-sdk-1.jar`.
6. To retry an upload, run **Release** with the existing release's tag selected, not a branch. Never change published bytes under the same version.
7. Verify repository-install preview, installation and a compatible update on a test device. Community directory submission is separate.

Package contract: [KS creating-plugins guide](https://github.com/jxlarrea/kiosk-satellite-plugins/blob/main/docs/creating-plugins.md#repository-and-release).
