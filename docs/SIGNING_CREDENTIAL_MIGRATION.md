# Historical signing credential migration

The one-time administrative migration on commit abf9094fea952b3cfdf23eef0beb5d2c3a7ee284 completed successfully in GitHub Actions run 46358279815. It is superseded by the Release-only workflow. Do not re-enable or dispatch the migration workflow. The owner reported the temporary environment secret was deleted; revoke the temporary PAT independently if not already done. Preserve the original production signer. See RELEASE_ACTIVATION.md.
