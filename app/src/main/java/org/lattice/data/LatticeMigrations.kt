package org.lattice.data

import androidx.room3.migration.Migration
import androidx.sqlite.SQLiteConnection
import androidx.sqlite.execSQL

/** Which of Lattice's own schema generations this is: 1 is the two SMS columns on `peers`. */
internal const val LATTICE_SCHEMA_GENERATION = 1

/** Room versions per generation: far more than Knit's schema will ever count to inside one. */
internal const val LATTICE_SCHEMA_STRIDE = 1000

/**
 * Lattice's migration registry, applied in [LatticeDatabase.build]: Knit's ([KnitMigrations], taken from upstream as it
 * is) moved into Lattice's own version range, plus the steps that carry an older Lattice database into it.
 *
 * The two projects numbered different schemas alike. Lattice v2 and v3 were Knit's v1 with `peers.phoneNumber` and then
 * `peers.profileSentAt`, while Knit's v2 and v3 are the ratchet and group-root tables. Opened under Knit's numbers, a
 * Lattice v3 file would skip both and fail at v4. So a Lattice version is `generation * 1000 + Knit's version`: a file at
 * `1000 + n` is Knit's schema `n` plus those two columns, and every Knit step runs on it unchanged, because none of them
 * rebuilds `peers` (`LatticeDatabaseMigrationTest` walks the whole chain and would fail on one that did).
 *
 * A file still under Knit's own number arrives one way: a Knit backup restored into Lattice (`data/backup/`), whose
 * schema passes the "not newer than ours" check. Knit had no backups before v4, so 1 to 3 always mean Lattice's.
 */
object LatticeMigrations {
    private const val V1 = 1
    private const val V2 = 2
    private const val V3 = 3
    private const val GENERATION_BASE = LATTICE_SCHEMA_GENERATION * LATTICE_SCHEMA_STRIDE

    /** The first Knit schema no Lattice build ever numbered: from here up, an unshifted number can only be Knit's. */
    private const val FIRST_KNIT_ONLY = V3 + 1

    private const val ADD_PHONE_NUMBER = "ALTER TABLE `peers` ADD COLUMN `phoneNumber` TEXT"
    private const val ADD_PROFILE_SENT_AT = "ALTER TABLE `peers` ADD COLUMN `profileSentAt` INTEGER"

    // [version]'s file holds Knit's schema [knit], short of the columns [missing] adds.
    private fun entryFrom(
        version: Int,
        knit: Int,
        vararg missing: String,
    ): Migration =
        object : Migration(version, GENERATION_BASE + knit) {
            override suspend fun migrate(connection: SQLiteConnection) = missing.forEach { connection.execSQL(it) }
        }

    /** [knit]'s step, on a Lattice file. */
    private fun shifted(knit: Migration): Migration =
        object : Migration(GENERATION_BASE + knit.startVersion, GENERATION_BASE + knit.endVersion) {
            override suspend fun migrate(connection: SQLiteConnection) = knit.migrate(connection)
        }

    val ALL: Array<Migration> =
        arrayOf(
            entryFrom(V1, knit = V1, ADD_PHONE_NUMBER, ADD_PROFILE_SENT_AT),
            entryFrom(V2, knit = V1, ADD_PROFILE_SENT_AT),
            entryFrom(V3, knit = V1),
        ) + (FIRST_KNIT_ONLY..KNIT_DB_SCHEMA_VERSION).map { entryFrom(it, knit = it, ADD_PHONE_NUMBER, ADD_PROFILE_SENT_AT) } +
            KnitMigrations.ALL.map(::shifted)
}
