# Stability / release pipeline transition (unreleased)

Status: draft. Do not merge or dispatch until the transport certificate, protected
environment and release-test compatibility have been reviewed. No Android build,
release publication or credential modification has been performed.

Baseline: main at 6f1a2716c2074111934aad0ab462bc8701952b71. Published v0.0.1 remains unchanged.
Application ID, signing alias, versionCode, versionName, database and user behavior
are unchanged. Shared Settings and About add backwards-compatible functionality (the reason for the earlier 0.1.0 MINOR recommendation). The owner has explicitly selected 0.0.2 for the next pre-1.0 release. The proposed versionCode is 20002; allocation remains pending review of all issued/reserved codes. See RELEASE_0_0_2_PREPARATION.md.

The proposed workflow is manual, exact-commit, Release-only, and separates the
unsigned build from signing. Only the encrypted CMS transfer crosses runners.
Only app-release.apk is a distributable output. Publication is intentionally
outside the workflow. The existing v0.0.1 assets must not be overwritten.

Required external configuration (managed privately by the authorized owner):
- Review and commit the public transport certificate at
  .github/release-tools/transport-cert.pem; never commit its private key.
- Configure a protected android-release environment restricted to reviewed main,
  with appropriate approval and access restrictions. Store the transport private
  key and existing release signing credentials only in that environment.
- Set ANDROID_RELEASE_CERT_SHA256 to the independently verified existing signer
  fingerprint. Do not rotate or replace the production signing key.
- Review branch protection, action pins, wrapper validation, release unit tests
  (including Compose/Robolectric), and removal of automatic dependency-review CI.
  Retain Dependabot security alerts and agree on a replacement dependency-review
  control before merge.
- Check exact-commit artifact reuse, active runs and budget before authorizing
  a manual dispatch. Verify all release gates, actual signed APK and installation
  over the current public release with dummy user data before publication.

The public certificate is intentionally not fabricated. Preflight fails closed
while it is absent. No debug or AAB fallback is permitted.

Integration follow-up: the dependency-review action was moved into the manual build job with explicit baseline and head SHAs; the skill runtime inventory init script is invoked in the same Release Gradle command. No additional jobs or automatic triggers. The check and inventory remain pending actual CI evidence.
