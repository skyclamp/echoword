package studio.pocket.echoword.data.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        WordEntity::class,
        CardEntity::class,
        RevlogEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class EchoWordDatabase : RoomDatabase() {
    abstract fun wordDao(): WordDao
    abstract fun cardDao(): CardDao
    abstract fun revlogDao(): RevlogDao

    companion object {
        private const val DATABASE_NAME = "echoword.db"

        fun create(context: Context): EchoWordDatabase =
            Room.databaseBuilder(
                context = context.applicationContext,
                klass = EchoWordDatabase::class.java,
                name = DATABASE_NAME,
            )
                // Development only: replace with explicit migrations before release builds.
                .fallbackToDestructiveMigration(dropAllTables = true)
                .build()
    }
}
