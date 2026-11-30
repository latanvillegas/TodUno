# One-time administrative migration (not an Android build)

This branch temporarily replaces the existing default-branch workflow at the same path. It is not a release workflow. No Android build, APK, artifact, Gradle, external transfer or tag is created. The migration is authorized by the owner. Review the exact diff before activating on main. The integrated release branch is intentionally unchanged.

## Preconditions
- Protected android-release environment: main only, required reviewer, admin bypass disabled.
- Existing repository-level KEYSTORE_BASE64, STORE_PASSWORD, KEY_PASSWORD, RELEASE_CERT_SHA256. Existing environment ANDROID_KEY_ALIAS=upload and public ANDROID_RELEASE_CERT_SHA256 match the published APK.
- Fine-grained PAT limited to latanvillegas/TodUno, Environments read/write and required Metadata read only, shortest available expiry. Store as environment secret TODUNO_MIGRATION_TOKEN, never in Git or chat. No existing destination secrets. Review this workflow and restrict any repository changes during the migration.
- Confirm no active Actions runs. Activate the reviewed administrative commit on main via fast-forward only, then manually dispatch the same full commit SHA. The environment reviewer must approve.
- On success revoke PAT at GitHub and remove temporary environment secret. Verify destination names. Keep original secrets until signed Release verification and explicit authorization to remove them. A failed or partial migration requires inspection before retry; do not overwrite existing destination secrets.
- Do not reinstate the old Debug/AAB workflow. Leave main temporarily migration-only until a separate authorized integration installs the Release-only workflow. Do not dispatch again. No version/tag changes.

The operation verifies the original public certificate and proves use of the private key via a CSR before writing secrets. It only writes to the named environment in the same repository. GitHub stores encrypted secret values; presence of names alone does not prove later release signing success.
