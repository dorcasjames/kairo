package com.example.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

enum class MessageMode {
    OFFLINE_COMMAND,
    GEMINI_AI,
    VISION_EYE,
    SYSTEM_GUARDRAIL
}

@Entity(tableName = "conversation_messages")
data class ConversationMessageEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val isUser: Boolean,
    val text: String,
    val mode: String,
    val personaId: String,
    val timestamp: Long = System.currentTimeMillis(),
    val attachmentSummary: String? = null
)

@Entity(tableName = "knowledge_notes")
data class KnowledgeNoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "Note",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "custom_personas")
data class CustomPersonaEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val roleSummary: String,
    val systemPrompt: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kairo_memories")
data class MemoryFactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val topic: String,
    val fact: String,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "emergency_contacts")
data class EmergencyContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val relation: String = "Emergency Contact",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "tasks_reminders")
data class TaskReminderEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val details: String = "",
    val dueAtMillis: Long? = null,
    val isCompleted: Boolean = false,
    val category: String = "General",
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kairo_alarms")
data class AlarmEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val hour: Int,
    val minute: Int,
    val label: String,
    val category: String = "Wake-Up",
    val recurringRule: String = "DAILY", // ONCE, DAILY, WEEKDAYS, WEEKENDS
    val soundLabel: String = "Default Alarm",
    val soundUri: String = "",
    val isEnabled: Boolean = true,
    val nextTriggerMillis: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "security_audit_logs")
data class AuditLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val action: String,
    val details: String,
    val status: String = "COMPLETED",
    val timestamp: Long = System.currentTimeMillis()
)

@Entity(tableName = "flashcards")
data class FlashcardEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val subject: String,
    val front: String,
    val back: String,
    val mastered: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "learning_progress")
data class LearningProgressEntity(
    @PrimaryKey val subject: String,
    val lessonsCompleted: Int = 0,
    val lastTopic: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "job_applications")
data class JobApplicationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val jobTitle: String,
    val company: String,
    val location: String,
    val applyUrl: String,
    val matchScore: Int,
    val status: String = "Saved",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "market_watchlist")
data class MarketWatchItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val symbol: String,
    val name: String,
    val assetType: String = "CRYPTO",
    val holdingQty: Double = 0.0,
    val alertAboveUsd: Double? = null,
    val alertBelowUsd: Double? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "shopping_cart")
data class CartItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val storeName: String,
    val unitPriceUsd: Double,
    val quantity: Int = 1,
    val productUrl: String,
    val addedViaVoice: Boolean = false,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "kairo_contacts")
data class KairoContactEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val phoneNumber: String,
    val relationship: String = "Contact",
    val createdAt: Long = System.currentTimeMillis()
)

@Dao
interface ConversationDao {
    @Query("SELECT * FROM conversation_messages ORDER BY timestamp ASC, id ASC")
    fun observeMessages(): Flow<List<ConversationMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMessage(message: ConversationMessageEntity): Long

    @Query("UPDATE conversation_messages SET text = :text, mode = :mode WHERE id = :id")
    suspend fun updateMessage(id: Long, text: String, mode: String)

    @Query("DELETE FROM conversation_messages")
    suspend fun clearAll()
}

@Dao
interface KnowledgeNoteDao {
    @Query("SELECT * FROM knowledge_notes ORDER BY updatedAt DESC")
    fun observeNotes(): Flow<List<KnowledgeNoteEntity>>

    @Query("SELECT * FROM knowledge_notes ORDER BY updatedAt DESC LIMIT 10")
    suspend fun getRecentNotes(): List<KnowledgeNoteEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: KnowledgeNoteEntity): Long

    @Query("DELETE FROM knowledge_notes WHERE id = :id")
    suspend fun deleteNote(id: Long)
}

@Dao
interface CustomPersonaDao {
    @Query("SELECT * FROM custom_personas ORDER BY createdAt DESC")
    fun observeCustomPersonas(): Flow<List<CustomPersonaEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertPersona(persona: CustomPersonaEntity): Long

    @Query("DELETE FROM custom_personas WHERE id = :id")
    suspend fun deletePersona(id: Long)
}

@Dao
interface MemoryFactDao {
    @Query("SELECT * FROM kairo_memories ORDER BY createdAt DESC")
    fun observeMemories(): Flow<List<MemoryFactEntity>>

    @Query("SELECT * FROM kairo_memories ORDER BY createdAt DESC LIMIT 20")
    suspend fun getRecentMemories(): List<MemoryFactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertMemory(memory: MemoryFactEntity): Long

    @Query("UPDATE kairo_memories SET topic = :topic, fact = :fact WHERE id = :id")
    suspend fun updateMemory(id: Long, topic: String, fact: String)

    @Query("DELETE FROM kairo_memories WHERE id = :id")
    suspend fun deleteMemory(id: Long)

    @Query("DELETE FROM kairo_memories")
    suspend fun clearAllMemories()
}

@Dao
interface EmergencyContactDao {
    @Query("SELECT * FROM emergency_contacts ORDER BY createdAt ASC")
    fun observeContacts(): Flow<List<EmergencyContactEntity>>

    @Query("SELECT * FROM emergency_contacts ORDER BY createdAt ASC")
    suspend fun getAllContacts(): List<EmergencyContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: EmergencyContactEntity): Long

    @Query("DELETE FROM emergency_contacts WHERE id = :id")
    suspend fun deleteContact(id: Long)
}

@Dao
interface TaskReminderDao {
    @Query("SELECT * FROM tasks_reminders ORDER BY isCompleted ASC, COALESCE(dueAtMillis, 9999999999999) ASC, createdAt DESC")
    fun observeTasks(): Flow<List<TaskReminderEntity>>

    @Query("SELECT * FROM tasks_reminders WHERE isCompleted = 0 ORDER BY createdAt DESC")
    suspend fun getOpenTasks(): List<TaskReminderEntity>

    @Query("SELECT * FROM tasks_reminders WHERE isCompleted = 0 AND dueAtMillis IS NOT NULL")
    suspend fun getPendingScheduledReminders(): List<TaskReminderEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertTask(task: TaskReminderEntity): Long

    @Query("UPDATE tasks_reminders SET isCompleted = :completed WHERE id = :id")
    suspend fun setCompleted(id: Long, completed: Boolean)

    @Query("DELETE FROM tasks_reminders WHERE id = :id")
    suspend fun deleteTask(id: Long)
}

@Dao
interface AlarmDao {
    @Query("SELECT * FROM kairo_alarms ORDER BY hour ASC, minute ASC")
    fun observeAlarms(): Flow<List<AlarmEntity>>

    @Query("SELECT * FROM kairo_alarms WHERE isEnabled = 1")
    suspend fun getEnabledAlarms(): List<AlarmEntity>

    @Query("SELECT * FROM kairo_alarms WHERE id = :id")
    suspend fun getAlarmById(id: Long): AlarmEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlarm(alarm: AlarmEntity): Long

    @Query("UPDATE kairo_alarms SET isEnabled = :enabled, nextTriggerMillis = :nextTriggerMillis WHERE id = :id")
    suspend fun updateAlarmStatus(id: Long, enabled: Boolean, nextTriggerMillis: Long)

    @Query("DELETE FROM kairo_alarms WHERE id = :id")
    suspend fun deleteAlarm(id: Long)
}

@Dao
interface AuditLogDao {
    @Query("SELECT * FROM security_audit_logs ORDER BY timestamp DESC LIMIT 50")
    fun observeAuditLogs(): Flow<List<AuditLogEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertLog(log: AuditLogEntity): Long

    @Query("DELETE FROM security_audit_logs")
    suspend fun clearLogs()
}

@Dao
interface FlashcardDao {
    @Query("SELECT * FROM flashcards ORDER BY createdAt DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertCard(card: FlashcardEntity): Long

    @Query("UPDATE flashcards SET mastered = :mastered WHERE id = :id")
    suspend fun setMastered(id: Long, mastered: Boolean)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteCard(id: Long)
}

@Dao
interface LearningProgressDao {
    @Query("SELECT * FROM learning_progress ORDER BY updatedAt DESC")
    fun observeProgress(): Flow<List<LearningProgressEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProgress(progress: LearningProgressEntity)
}

@Dao
interface JobApplicationDao {
    @Query("SELECT * FROM job_applications ORDER BY updatedAt DESC")
    fun observeApplications(): Flow<List<JobApplicationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertApplication(app: JobApplicationEntity): Long

    @Query("UPDATE job_applications SET status = :status, updatedAt = :updatedAt WHERE id = :id")
    suspend fun updateStatus(id: Long, status: String, updatedAt: Long)

    @Query("DELETE FROM job_applications WHERE id = :id")
    suspend fun deleteApplication(id: Long)
}

@Dao
interface MarketWatchDao {
    @Query("SELECT * FROM market_watchlist ORDER BY createdAt DESC")
    fun observeWatchlist(): Flow<List<MarketWatchItemEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertWatchItem(item: MarketWatchItemEntity): Long

    @Query("DELETE FROM market_watchlist WHERE id = :id")
    suspend fun deleteWatchItem(id: Long)
}

@Dao
interface CartItemDao {
    @Query("SELECT * FROM shopping_cart ORDER BY createdAt DESC")
    fun observeCart(): Flow<List<CartItemEntity>>

    @Query("SELECT * FROM shopping_cart ORDER BY createdAt DESC")
    suspend fun getCartItems(): List<CartItemEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertItem(item: CartItemEntity): Long

    @Query("UPDATE shopping_cart SET quantity = :quantity WHERE id = :id")
    suspend fun updateQuantity(id: Long, quantity: Int)

    @Query("DELETE FROM shopping_cart WHERE id = :id")
    suspend fun deleteItem(id: Long)

    @Query("DELETE FROM shopping_cart")
    suspend fun clearCart()
}

@Dao
interface KairoContactDao {
    @Query("SELECT * FROM kairo_contacts ORDER BY name ASC")
    fun observeContacts(): Flow<List<KairoContactEntity>>

    @Query("SELECT * FROM kairo_contacts ORDER BY name ASC")
    suspend fun getAllContacts(): List<KairoContactEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertContact(contact: KairoContactEntity): Long

    @Query("DELETE FROM kairo_contacts WHERE id = :id")
    suspend fun deleteContact(id: Long)
}

@Database(
    entities = [
        ConversationMessageEntity::class,
        KnowledgeNoteEntity::class,
        CustomPersonaEntity::class,
        MemoryFactEntity::class,
        EmergencyContactEntity::class,
        TaskReminderEntity::class,
        AlarmEntity::class,
        AuditLogEntity::class,
        FlashcardEntity::class,
        LearningProgressEntity::class,
        JobApplicationEntity::class,
        MarketWatchItemEntity::class,
        CartItemEntity::class,
        KairoContactEntity::class
    ],
    version = 5,
    exportSchema = false
)
abstract class KairoDatabase : RoomDatabase() {
    abstract fun conversationDao(): ConversationDao
    abstract fun knowledgeNoteDao(): KnowledgeNoteDao
    abstract fun customPersonaDao(): CustomPersonaDao
    abstract fun memoryFactDao(): MemoryFactDao
    abstract fun emergencyContactDao(): EmergencyContactDao
    abstract fun taskReminderDao(): TaskReminderDao
    abstract fun alarmDao(): AlarmDao
    abstract fun auditLogDao(): AuditLogDao
    abstract fun flashcardDao(): FlashcardDao
    abstract fun learningProgressDao(): LearningProgressDao
    abstract fun jobApplicationDao(): JobApplicationDao
    abstract fun marketWatchDao(): MarketWatchDao
    abstract fun cartItemDao(): CartItemDao
    abstract fun kairoContactDao(): KairoContactDao

    companion object {
        @Volatile
        private var INSTANCE: KairoDatabase? = null

        fun getInstance(context: Context): KairoDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    KairoDatabase::class.java,
                    "kairo_offline_db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}

class KairoRepository(private val db: KairoDatabase) {
    val messages: Flow<List<ConversationMessageEntity>> = db.conversationDao().observeMessages()
    val notes: Flow<List<KnowledgeNoteEntity>> = db.knowledgeNoteDao().observeNotes()
    val customPersonas: Flow<List<CustomPersonaEntity>> = db.customPersonaDao().observeCustomPersonas()
    val memories: Flow<List<MemoryFactEntity>> = db.memoryFactDao().observeMemories()
    val emergencyContacts: Flow<List<EmergencyContactEntity>> = db.emergencyContactDao().observeContacts()
    val tasks: Flow<List<TaskReminderEntity>> = db.taskReminderDao().observeTasks()
    val alarms: Flow<List<AlarmEntity>> = db.alarmDao().observeAlarms()
    val auditLogs: Flow<List<AuditLogEntity>> = db.auditLogDao().observeAuditLogs()
    val flashcards: Flow<List<FlashcardEntity>> = db.flashcardDao().observeFlashcards()
    val learningProgress: Flow<List<LearningProgressEntity>> = db.learningProgressDao().observeProgress()
    val jobApplications: Flow<List<JobApplicationEntity>> = db.jobApplicationDao().observeApplications()
    val marketWatchlist: Flow<List<MarketWatchItemEntity>> = db.marketWatchDao().observeWatchlist()
    val shoppingCart: Flow<List<CartItemEntity>> = db.cartItemDao().observeCart()
    val kairoContacts: Flow<List<KairoContactEntity>> = db.kairoContactDao().observeContacts()

    suspend fun addMessage(
        isUser: Boolean,
        text: String,
        mode: MessageMode,
        personaId: String,
        attachmentSummary: String? = null
    ): Long = db.conversationDao().insertMessage(
        ConversationMessageEntity(
            isUser = isUser,
            text = text,
            mode = mode.name,
            personaId = personaId,
            attachmentSummary = attachmentSummary
        )
    )

    suspend fun updateMessage(id: Long, text: String, mode: MessageMode) {
        db.conversationDao().updateMessage(id, text, mode.name)
    }

    suspend fun clearConversation() {
        db.conversationDao().clearAll()
    }

    suspend fun addNote(title: String, content: String, category: String = "Note"): Long {
        return db.knowledgeNoteDao().insertNote(
            KnowledgeNoteEntity(
                title = title.trim(),
                content = content.trim(),
                category = category
            )
        )
    }

    suspend fun deleteNote(id: Long) {
        db.knowledgeNoteDao().deleteNote(id)
    }

    suspend fun addMemory(topic: String, fact: String): Long {
        return db.memoryFactDao().insertMemory(
            MemoryFactEntity(
                topic = topic.trim().ifBlank { "General" },
                fact = fact.trim()
            )
        )
    }

    suspend fun updateMemory(id: Long, topic: String, fact: String) {
        db.memoryFactDao().updateMemory(
            id = id,
            topic = topic.trim().ifBlank { "General" },
            fact = fact.trim()
        )
    }

    suspend fun deleteMemory(id: Long) {
        db.memoryFactDao().deleteMemory(id)
    }

    suspend fun clearAllMemories() {
        db.memoryFactDao().clearAllMemories()
    }

    suspend fun addEmergencyContact(name: String, phone: String, relation: String): Long {
        return db.emergencyContactDao().insertContact(
            EmergencyContactEntity(
                name = name.trim(),
                phoneNumber = phone.trim(),
                relation = relation.trim().ifBlank { "Emergency Contact" }
            )
        )
    }

    suspend fun deleteEmergencyContact(id: Long) {
        db.emergencyContactDao().deleteContact(id)
    }

    suspend fun getEmergencyContacts(): List<EmergencyContactEntity> {
        return db.emergencyContactDao().getAllContacts()
    }

    suspend fun addTask(title: String, details: String = "", dueAtMillis: Long? = null, category: String = "Task"): Long {
        return db.taskReminderDao().insertTask(
            TaskReminderEntity(
                title = title.trim(),
                details = details.trim(),
                dueAtMillis = dueAtMillis,
                category = category
            )
        )
    }

    suspend fun setTaskCompleted(id: Long, completed: Boolean) {
        db.taskReminderDao().setCompleted(id, completed)
    }

    suspend fun deleteTask(id: Long) {
        db.taskReminderDao().deleteTask(id)
    }

    suspend fun getOpenTasks(): List<TaskReminderEntity> {
        return db.taskReminderDao().getOpenTasks()
    }

    suspend fun addAlarm(alarm: AlarmEntity): Long = db.alarmDao().insertAlarm(alarm)

    suspend fun updateAlarmStatus(id: Long, enabled: Boolean, nextTriggerMillis: Long) {
        db.alarmDao().updateAlarmStatus(id, enabled, nextTriggerMillis)
    }

    suspend fun deleteAlarm(id: Long) {
        db.alarmDao().deleteAlarm(id)
    }

    suspend fun getAlarmById(id: Long): AlarmEntity? = db.alarmDao().getAlarmById(id)

    suspend fun getEnabledAlarms(): List<AlarmEntity> = db.alarmDao().getEnabledAlarms()

    suspend fun getPendingScheduledReminders(): List<TaskReminderEntity> =
        db.taskReminderDao().getPendingScheduledReminders()

    suspend fun addAuditLog(action: String, details: String, status: String = "COMPLETED") {
        db.auditLogDao().insertLog(
            AuditLogEntity(
                action = action.trim().take(80),
                details = details.trim().take(240),
                status = status.trim().take(32)
            )
        )
    }

    suspend fun clearAuditLogs() {
        db.auditLogDao().clearLogs()
    }

    suspend fun buildVaultAndMemoryContext(maxChars: Int = 2200): String {
        val builder = StringBuilder()
        val recentMemories = db.memoryFactDao().getRecentMemories()
        if (recentMemories.isNotEmpty()) {
            builder.appendLine("LONG-TERM MEMORY:")
            for (mem in recentMemories) {
                val line = "- [${mem.topic}] ${mem.fact}\n"
                if (builder.length + line.length > maxChars / 2) break
                builder.append(line)
            }
        }
        val recentNotes = db.knowledgeNoteDao().getRecentNotes()
        if (recentNotes.isNotEmpty()) {
            builder.appendLine("SAVED NOTES & DOCUMENTS:")
            for (note in recentNotes) {
                val line = "- [${note.category}] ${note.title}: ${note.content}\n"
                if (builder.length + line.length > maxChars) break
                builder.append(line)
            }
        }
        return builder.toString().trim()
    }

    suspend fun addCustomPersona(name: String, roleSummary: String, systemPrompt: String): Long {
        return db.customPersonaDao().insertPersona(
            CustomPersonaEntity(
                name = name.trim(),
                roleSummary = roleSummary.trim(),
                systemPrompt = systemPrompt.trim()
            )
        )
    }

    suspend fun deleteCustomPersona(id: Long) {
        db.customPersonaDao().deletePersona(id)
    }

    suspend fun addFlashcard(subject: String, front: String, back: String): Long =
        db.flashcardDao().insertCard(FlashcardEntity(subject = subject.trim(), front = front.trim(), back = back.trim()))

    suspend fun setFlashcardMastered(id: Long, mastered: Boolean) =
        db.flashcardDao().setMastered(id, mastered)

    suspend fun deleteFlashcard(id: Long) = db.flashcardDao().deleteCard(id)

    suspend fun recordLearningSession(subject: String, lastTopic: String, existingCount: Int) {
        db.learningProgressDao().upsertProgress(
            LearningProgressEntity(
                subject = subject,
                lessonsCompleted = existingCount + 1,
                lastTopic = lastTopic.trim().take(80),
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun saveJobApplication(
        jobTitle: String,
        company: String,
        location: String,
        applyUrl: String,
        matchScore: Int
    ): Long = db.jobApplicationDao().insertApplication(
        JobApplicationEntity(
            jobTitle = jobTitle.trim(),
            company = company.trim(),
            location = location.trim(),
            applyUrl = applyUrl.trim(),
            matchScore = matchScore
        )
    )

    suspend fun updateJobApplicationStatus(id: Long, status: String) =
        db.jobApplicationDao().updateStatus(id, status, System.currentTimeMillis())

    suspend fun deleteJobApplication(id: Long) = db.jobApplicationDao().deleteApplication(id)

    suspend fun addWatchItem(
        symbol: String,
        name: String,
        assetType: String,
        holdingQty: Double,
        alertAboveUsd: Double?,
        alertBelowUsd: Double?
    ): Long = db.marketWatchDao().insertWatchItem(
        MarketWatchItemEntity(
            symbol = symbol.trim().uppercase(),
            name = name.trim(),
            assetType = assetType,
            holdingQty = holdingQty.coerceAtLeast(0.0),
            alertAboveUsd = alertAboveUsd,
            alertBelowUsd = alertBelowUsd
        )
    )

    suspend fun deleteWatchItem(id: Long) = db.marketWatchDao().deleteWatchItem(id)

    suspend fun addCartItem(
        name: String,
        storeName: String,
        unitPriceUsd: Double,
        quantity: Int,
        productUrl: String,
        addedViaVoice: Boolean
    ): Long = db.cartItemDao().insertItem(
        CartItemEntity(
            name = name.trim(),
            storeName = storeName.trim(),
            unitPriceUsd = unitPriceUsd.coerceAtLeast(0.0),
            quantity = quantity.coerceAtLeast(1),
            productUrl = productUrl.trim(),
            addedViaVoice = addedViaVoice
        )
    )

    suspend fun updateCartQuantity(id: Long, quantity: Int) {
        if (quantity <= 0) {
            db.cartItemDao().deleteItem(id)
        } else {
            db.cartItemDao().updateQuantity(id, quantity)
        }
    }

    suspend fun deleteCartItem(id: Long) = db.cartItemDao().deleteItem(id)

    suspend fun getCartItems(): List<CartItemEntity> = db.cartItemDao().getCartItems()

    suspend fun clearCart() = db.cartItemDao().clearCart()

    suspend fun addKairoContact(name: String, phone: String, relationship: String): Long =
        db.kairoContactDao().insertContact(
            KairoContactEntity(
                name = name.trim(),
                phoneNumber = phone.trim(),
                relationship = relationship.trim().ifBlank { "Contact" }
            )
        )

    suspend fun deleteKairoContact(id: Long) = db.kairoContactDao().deleteContact(id)

    suspend fun getKairoContacts(): List<KairoContactEntity> = db.kairoContactDao().getAllContacts()

    suspend fun clearAllUserData() {
        db.clearAllTables()
    }
}
