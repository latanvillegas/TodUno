# Room schema history

The current database version is 5. The existing migrations 3→4 and 4→5 remain unchanged. Schema export is enabled through the existing KSP processor; the first authorized Release compilation must generate the actual Room v5 JSON. Review and commit that generated file before release approval.

Do not invent the historical Room identity hashes. Obtain v3/v4 schema files from the exact historical source/toolchain and compare against the existing synthetic upgrade test and real upgrade data. Do not use destructive migrations.

Reference: https://developer.android.com/training/data-storage/room/migrating-db-versions
