package studio.pocket.echoword.data.db

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "words",
    indices = [
        Index(value = ["word"], unique = true),
    ],
)
data class WordEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String?,
    val meaningCn: String?,
    val meaningEn: String?,
    val example: String?,
    val cloze: String?,
    val audioUri: String?,
    val tags: String?,
    val createdAtEpochSeconds: Long,
    val updatedAtEpochSeconds: Long,
)

@Entity(
    tableName = "cards",
    foreignKeys = [
        ForeignKey(
            entity = WordEntity::class,
            parentColumns = ["id"],
            childColumns = ["wordId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["wordId"]),
        Index(value = ["wordId", "isActive"]),
        Index(value = ["isActive", "queue", "due"]),
        Index(value = ["wordId", "cardKind", "clozeOrdinal"], unique = true),
    ],
)
data class CardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val wordId: Long,
    val cardKind: String,
    @ColumnInfo(name = "ctype") val typeCode: Int,
    @ColumnInfo(name = "queue") val queueCode: Int,
    val due: Long,
    val intervalDays: Int,
    val easeFactor: Int,
    val reps: Int,
    val lapses: Int,
    val remainingSteps: Int,
    val stability: Double?,
    val difficulty: Double?,
    val desiredRetention: Double,
    val decay: Double,
    val lastReviewTime: Long?,
    val lastReviewDay: Int?,
    val customData: String?,
    val isActive: Boolean,
    val clozeOrdinal: Int,
)

@Entity(
    tableName = "revlog",
    indices = [
        Index(value = ["cardId"]),
        Index(value = ["reviewedAtEpochSeconds"]),
    ],
)
data class RevlogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val cardId: Long,
    val reviewedAtEpochSeconds: Long,
    val rating: Int,
    val interval: Int,
    val lastInterval: Int,
    val factor: Int,
    val takenMillis: Int,
    val reviewKind: Int,
)
