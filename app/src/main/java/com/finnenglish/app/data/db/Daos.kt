package com.finnenglish.app.data.db

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface WordDao {
    @Query("SELECT COUNT(*) FROM words")
    suspend fun countAll(): Int

    @Query("SELECT COUNT(*) FROM words")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE status = 'mastered'")
    fun observeMasteredCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE status = 'learning'")
    fun observeLearningCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE status != 'new' AND nextReviewAt <= :now")
    fun observeDueCount(now: Long): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = :level")
    suspend fun countByLevel(level: String): Int

    @Query("SELECT COUNT(*) FROM words WHERE level = :level AND status = 'mastered'")
    suspend fun countMasteredByLevel(level: String): Int

    @Query("SELECT COUNT(*) FROM words WHERE level = :level AND status != 'new'")
    suspend fun countStartedByLevel(level: String): Int

    @Query("SELECT * FROM words WHERE status != 'new' AND nextReviewAt <= :now ORDER BY nextReviewAt ASC LIMIT :limit")
    suspend fun getDueWords(now: Long, limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE status = 'new' AND level = :level ORDER BY orderIndex ASC LIMIT :limit")
    suspend fun getNewWordsByLevel(level: String, limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE status = 'new' ORDER BY CASE level WHEN 'daily' THEN 1 WHEN 'cet4' THEN 2 WHEN 'cet6' THEN 3 ELSE 0 END, orderIndex ASC LIMIT :limit")
    suspend fun getNextNewWords(limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE packId = :packId ORDER BY orderIndex ASC LIMIT :limit")
    suspend fun getWordsByPack(packId: String, limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE level = :level ORDER BY orderIndex ASC LIMIT :limit")
    suspend fun getWordsByLevel(level: String, limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE wrongCount > 0 ORDER BY wrongCount DESC, lastReviewedAt DESC LIMIT :limit")
    suspend fun getWeakWords(limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE status != 'new' ORDER BY lastReviewedAt DESC LIMIT :limit")
    suspend fun getStudiedWords(limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE isFavorite = 1 ORDER BY lastReviewedAt DESC")
    fun observeFavorites(): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE wrongCount > 0 ORDER BY wrongCount DESC LIMIT 200")
    fun observeWrongWords(): Flow<List<WordEntity>>

    @Query(
        "SELECT * FROM words WHERE (:level = 'all' OR level = :level) " +
            "AND (:query = '' OR word LIKE '%' || :query || '%' OR meaning LIKE '%' || :query || '%') " +
            "ORDER BY CASE level WHEN 'custom' THEN 0 WHEN 'daily' THEN 1 WHEN 'cet4' THEN 2 ELSE 3 END, orderIndex ASC LIMIT :limit"
    )
    fun searchWords(level: String, query: String, limit: Int = 180): Flow<List<WordEntity>>

    @Query("SELECT * FROM words WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): WordEntity?

    @Query("SELECT * FROM words WHERE LOWER(word) = LOWER(:word) LIMIT 1")
    suspend fun getBySpelling(word: String): WordEntity?

    @Query("SELECT * FROM words ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomWords(limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE id != :excludeId AND level = :level ORDER BY RANDOM() LIMIT :limit")
    suspend fun getRandomDistractors(excludeId: String, level: String, limit: Int): List<WordEntity>

    @Query("SELECT * FROM words WHERE status != 'new' OR isFavorite = 1 OR wrongCount > 0")
    suspend fun getAllProgressedWords(): List<WordEntity>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(words: List<WordEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(word: WordEntity)

    @Update
    suspend fun update(word: WordEntity)

    @Query("UPDATE words SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)

    @Query("UPDATE words SET status = 'learning', nextReviewAt = 0 WHERE packId = :packId AND status = 'new'")
    suspend fun activatePackWords(packId: String)

    @Query("SELECT COUNT(*) FROM words WHERE packId = :packId")
    suspend fun countByPack(packId: String): Int

    @Query("SELECT COUNT(*) FROM words WHERE level = 'daily'")
    fun observeDailyTotal(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = 'daily' AND status = 'mastered'")
    fun observeDailyMastered(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = 'cet4'")
    fun observeCet4Total(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = 'cet4' AND status = 'mastered'")
    fun observeCet4Mastered(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = 'cet6'")
    fun observeCet6Total(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = 'cet6' AND status = 'mastered'")
    fun observeCet6Mastered(): Flow<Int>

    @Query("SELECT COUNT(*) FROM words WHERE level = 'custom'")
    fun observeCustomTotal(): Flow<Int>
}

@Dao
interface ScenarioDao {
    @Query("SELECT COUNT(*) FROM scenarios")
    suspend fun countAll(): Int

    @Query("SELECT * FROM scenarios ORDER BY phase ASC, targetDay ASC, id ASC")
    fun observeAll(): Flow<List<ScenarioEntity>>

    @Query("SELECT * FROM scenarios")
    suspend fun getAll(): List<ScenarioEntity>

    @Query("SELECT * FROM scenarios WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): ScenarioEntity?

    @Query("SELECT * FROM scenarios WHERE id = :id LIMIT 1")
    fun observeById(id: String): Flow<ScenarioEntity?>

    @Query("SELECT COUNT(*) FROM scenarios WHERE completedCount > 0")
    fun observeCompletedCount(): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<ScenarioEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: ScenarioEntity)

    @Update
    suspend fun update(item: ScenarioEntity)
}

@Dao
interface DailyPhraseDao {
    @Query("SELECT COUNT(*) FROM daily_phrases")
    suspend fun countAll(): Int

    @Query("SELECT * FROM daily_phrases ORDER BY category ASC, id ASC")
    fun observeAll(): Flow<List<DailyPhraseEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(items: List<DailyPhraseEntity>)

    @Query("UPDATE daily_phrases SET isFavorite = :favorite WHERE id = :id")
    suspend fun setFavorite(id: String, favorite: Boolean)
}

@Dao
interface StudyPackDao {
    @Query("SELECT * FROM study_packs ORDER BY CASE source WHEN 'builtin' THEN 0 WHEN 'ai' THEN 1 WHEN 'remote' THEN 2 ELSE 3 END, syncedAt DESC")
    fun observeAll(): Flow<List<StudyPackEntity>>

    @Query("SELECT * FROM study_packs WHERE source != 'builtin'")
    suspend fun getCustomPacks(): List<StudyPackEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(pack: StudyPackEntity)

    @Query("DELETE FROM study_packs WHERE id = :id AND source != 'builtin'")
    suspend fun deleteCustom(id: String)
}

@Dao
interface ChatMessageDao {
    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    fun observeBySession(sessionId: String): Flow<List<ChatMessageEntity>>

    @Query("SELECT * FROM chat_messages WHERE sessionId = :sessionId ORDER BY createdAt ASC, id ASC")
    suspend fun getBySession(sessionId: String): List<ChatMessageEntity>

    @Insert
    suspend fun insert(message: ChatMessageEntity): Long

    @Query("DELETE FROM chat_messages WHERE sessionId = :sessionId")
    suspend fun clearSession(sessionId: String)
}

@Dao
interface DailyLogDao {
    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC LIMIT :limit")
    fun observeRecent(limit: Int = 30): Flow<List<DailyLogEntity>>

    @Query("SELECT * FROM daily_logs ORDER BY dateKey DESC")
    suspend fun getAll(): List<DailyLogEntity>

    @Query("SELECT * FROM daily_logs WHERE dateKey = :dateKey LIMIT 1")
    suspend fun getByDate(dateKey: String): DailyLogEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(log: DailyLogEntity)
}

@Dao
interface CoachReportDao {
    @Query("SELECT * FROM coach_reports ORDER BY createdAt DESC LIMIT 10")
    fun observeRecent(): Flow<List<CoachReportEntity>>

    @Query("SELECT * FROM coach_reports ORDER BY createdAt DESC LIMIT 1")
    suspend fun getLatest(): CoachReportEntity?

    @Insert
    suspend fun insert(report: CoachReportEntity): Long
}
