# Room schema history

The stabilization branch proposes database version 6. The new migration 5→6 adds only a nullable externalUid TEXT column. Existing migrations 3→4 and 4→5 remain unchanged. No destructive fallback. Schema export is enabled through the existing KSP processor; obtain authentic v5 schema from the prior reviewed checkout and generate actual v6 JSON in the authorized build. Review and commit the generated files before release approval.

Do not invent historical Room identity hashes. Obtain v3/v4/v5 schema files from their exact historical source/toolchain and compare against synthetic and real upgrade data. The candidate must not be merged or signed before migration validation.

Reference: https://developer.android.com/training/data-storage/room/migrating-db-versions
