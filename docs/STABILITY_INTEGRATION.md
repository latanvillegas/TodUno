# Stability integration candidate

Baseline: 6f1a2716c2074111934aad0ab462bc8701952b71 (published v0.0.1, source versionCode 20001).
All six slices included: 43b9c6488a85893fb84f7d07d05f16533769419e, c4ae686174ff1f576ba1458cafa2da05447956d1, 30c0964d8ce180e93675e768a6fb3e19669d2e7d, 63a1a8ea7dec6ebeef8b352ebc7b1c8f398c19ce, 20aa404651c1089e8c76b8f73b2049fe71487541, 5a9fda0b19a13deeb7da2e44a04f10d8090ba9a2.
Three shared files merged by non-overlapping base-relative changes.

## Version decision
Proposed 0.1.0 (MINOR) instead of initial 0.0.2 PATCH because Settings and About add compatible user functionality. Source identity remains 0.0.1 / 20001 until all issued/reserved version codes are verified; never distribute the integrated bytes under the old identity. Workflow rejects the existing release identity. Preserve application ID, signing alias upload, SDK targets, Room v4, JSON v1.

## Release gates
- Do not create a main-targeted PR while its active workflow executes Debug tasks.
- Review source and workflow pins, verify Gradle wrapper, and check GitHub dependency graph availability. The existing high-severity dependency review action now compares the exact baseline and candidate SHAs within the manual build job; no new job or automatic trigger. The skill runtime inventory task runs in the same Gradle invocation. Both remain unexecuted; graph coverage and actual inventory must be reviewed before distribution.
- Configure protected android-release environment restricted to reviewed default branch. Commit only transport public certificate. Use existing production credentials as ANDROID_KEYSTORE_BASE64, ANDROID_KEYSTORE_PASSWORD, ANDROID_KEY_ALIAS (upload), ANDROID_KEY_PASSWORD; distinct ANDROID_TRANSPORT_PRIVATE_KEY. Independently verify ANDROID_RELEASE_CERT_SHA256 against previously distributed APK. Never rotate production key.
- Run skill controller with complete reviewed checkout, active-run and exact-commit budget checks; dispatch only authorized default-branch commit. No automatic publication.
- All Android tests, lint, signed APK verification, device upgrade/data, real alarms, TalkBack and performance are pending. Earlier Python tests mocked Android tools. Host-test Compose manifest added to test classpath, not runtime. Verify package contents.
- Verify store metadata, notices and credits. Preserve v0.0.1 published assets.

No credential changes, dispatch, tag, publication or main merge performed.
