package com.example.data.db

import android.content.Context
import androidx.room.*
import kotlinx.coroutines.flow.Flow

// --- Room Entities ---

@Entity(tableName = "sessions")
data class Session(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val targetLanguage: String, // e.g., "English", "Japanese", "French", "Spanish"
    val difficultyLevel: String, // e.g., "Beginner", "Intermediate", "Advanced"
    val systemPrompt: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "messages")
data class Message(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val role: String, // "user" or "assistant"
    val text: String,
    val translation: String? = null,
    val phonetic: String? = null,
    val correctionsJson: String? = null, // JSON-serialized grammar/phrase corrections
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class Flashcard(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val word: String,
    val phonetic: String? = null,
    val definition: String,
    val translation: String,
    val contextSentence: String? = null,
    val language: String,
    val boxNumber: Int = 1, // Leitner box (1 to 5)
    val nextReviewTime: Long = System.currentTimeMillis(),
    val mastered: Boolean = false,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "reports")
data class CorrectionReport(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val sessionId: Long,
    val originalText: String,
    val correctedText: String,
    val explanation: String,
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "model_infos")
data class ModelInfo(
    @PrimaryKey val id: String, // Composite unique key: "$baseUrl::$modelId"
    val modelId: String,       // e.g. "deepseek/deepseek-v4-pro"
    val baseUrl: String,       // e.g. "https://openrouter.ai/api/v1"
    val name: String,          // e.g. "DeepSeek-V4-Pro"
    val company: String? = null,
    val description: String? = null,
    val contextWindow: Long = 0,
    val maxTokens: Long = 0,
    val supportsPromptCache: Boolean = false,
    val inputModalities: String = "text",
    val outputModalities: String = "text",
    val promptPrice: String? = null,
    val completionPrice: String? = null,
    val cachePrice: String? = null,
    val supportedApis: String? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

// --- DAOs ---

@Dao
interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY timestamp DESC")
    fun getAllSessions(): Flow<List<Session>>

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    suspend fun getSessionById(id: Long): Session?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSession(session: Session): Long

    @Query("DELETE FROM sessions WHERE id = :id")
    suspend fun deleteSession(id: Long)
}

@Dao
interface MessageDao {
    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY timestamp ASC")
    fun getMessagesForSession(sessionId: Long): Flow<List<Message>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: Message): Long

    @Query("DELETE FROM messages WHERE sessionId = :sessionId")
    suspend fun deleteMessagesForSession(sessionId: Long)
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY timestamp DESC")
    fun getAllFlashcards(): Flow<List<Flashcard>>

    @Query("SELECT * FROM flashcards WHERE word = :word LIMIT 1")
    suspend fun getFlashcardByWord(word: String): Flashcard?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertFlashcard(flashcard: Flashcard): Long

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: Long)
}

@Dao
interface ReportDao {
    @Query("SELECT * FROM reports ORDER BY timestamp DESC")
    fun getAllReports(): Flow<List<CorrectionReport>>

    @Query("SELECT * FROM reports WHERE sessionId = :sessionId ORDER BY timestamp DESC")
    fun getReportsForSession(sessionId: Long): Flow<List<CorrectionReport>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertReport(report: CorrectionReport): Long
}

@Dao
interface ModelInfoDao {
    @Query("SELECT * FROM model_infos WHERE baseUrl = :baseUrl ORDER BY name ASC")
    fun getModelsForBaseUrl(baseUrl: String): Flow<List<ModelInfo>>

    @Query("SELECT * FROM model_infos WHERE baseUrl = :baseUrl ORDER BY name ASC")
    suspend fun getModelsForBaseUrlSync(baseUrl: String): List<ModelInfo>

    @Query("SELECT * FROM model_infos WHERE baseUrl = :baseUrl AND (modelId LIKE '%' || :query || '%' OR name LIKE '%' || :query || '%') ORDER BY name ASC")
    suspend fun searchModels(baseUrl: String, query: String): List<ModelInfo>

    @Query("SELECT * FROM model_infos ORDER BY updatedAt DESC")
    fun getAllModels(): Flow<List<ModelInfo>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertModels(models: List<ModelInfo>)

    @Query("DELETE FROM model_infos WHERE baseUrl = :baseUrl")
    suspend fun deleteForBaseUrl(baseUrl: String)
}

// --- Database class ---

@Database(
    entities = [Session::class, Message::class, Flashcard::class, CorrectionReport::class, ModelInfo::class],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun sessionDao(): SessionDao
    abstract fun messageDao(): MessageDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun reportDao(): ReportDao
    abstract fun modelInfoDao(): ModelInfoDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getDatabase(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "omnilingua_database"
                ).fallbackToDestructiveMigration().build()
                INSTANCE = instance
                instance
            }
        }
    }
}
