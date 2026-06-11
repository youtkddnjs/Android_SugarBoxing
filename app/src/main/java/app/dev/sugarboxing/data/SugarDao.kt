package app.dev.sugarboxing.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface SugarDao {
    @Query("SELECT * FROM members ORDER BY registeredAt DESC")
    fun observeMembers(): Flow<List<MemberEntity>>

    @Query("SELECT * FROM members")
    suspend fun getMembers(): List<MemberEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveMember(member: MemberEntity): Long

    @Delete
    suspend fun deleteMember(member: MemberEntity)

    @Query("DELETE FROM members")
    suspend fun deleteAllMembers()

    @Query("DELETE FROM sqlite_sequence WHERE name = 'members'")
    suspend fun resetMemberIds()

    @Query("SELECT * FROM combinations ORDER BY createdAt DESC")
    fun observeCombinations(): Flow<List<CombinationEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveCombination(combination: CombinationEntity)
}
