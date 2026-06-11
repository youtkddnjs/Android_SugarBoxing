package app.dev.sugarboxing.data

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SugarRepository(context: Context) {
    private val dao = SugarDatabase.get(context).sugarDao()
    private val crypto = CryptoManager()

    val members: Flow<List<Member>> = dao.observeMembers()
        .map { list -> list.map(::decrypt) }
        .flowOn(Dispatchers.Default)
    val combinations: Flow<List<CombinationEntity>> = dao.observeCombinations()
        .map { list -> list.map(::decryptCombination) }
        .flowOn(Dispatchers.Default)

    suspend fun saveMember(member: Member) {
        val encrypted = withContext(Dispatchers.Default) { encrypt(member) }
        dao.saveMember(encrypted)
    }

    suspend fun deleteMember(member: Member) {
        val encrypted = withContext(Dispatchers.Default) { encrypt(member) }
        dao.deleteMember(encrypted)
    }

    suspend fun deleteAllMembers() {
        dao.deleteAllMembers()
        dao.resetMemberIds()
    }

    suspend fun addCombination(content: String) {
        dao.saveCombination(
            CombinationEntity(
                date = java.time.LocalDate.now().toString(),
                content = content.trim()
            )
        )
    }

    suspend fun membersForReminder(): List<Member> = withContext(Dispatchers.Default) {
        dao.getMembers().map(::decrypt)
    }

    fun decryptCombination(entity: CombinationEntity): CombinationEntity =
        entity.copy(content = decryptOrPlain(entity.content))

    private fun encrypt(member: Member): MemberEntity = MemberEntity(
        id = member.id,
        photoUri = member.photoUri,
        name = crypto.encrypt(member.name),
        birthDate = crypto.encrypt(member.birthDate),
        age = member.age,
        phone = crypto.encrypt(member.phone),
        emergencyName = member.emergencyName,
        emergencyPhone = member.emergencyPhone,
        job = member.job,
        school = member.school,
        gender = member.gender,
        startDate = member.startDate,
        endDate = member.endDate,
        usesLocker = member.usesLocker,
        lockerNumber = member.lockerNumber,
        motivation = member.motivation,
        goals = member.goals,
        notes = member.notes,
        workoutTime = member.workoutTime,
        address = crypto.encrypt(member.address),
    )

    private fun decrypt(entity: MemberEntity): Member = Member(
        id = entity.id,
        photoUri = entity.photoUri,
        name = decryptOrPlain(entity.name),
        birthDate = decryptOrPlain(entity.birthDate),
        age = entity.age,
        phone = decryptOrPlain(entity.phone),
        emergencyName = decryptOrPlain(entity.emergencyName),
        emergencyPhone = decryptOrPlain(entity.emergencyPhone),
        job = decryptOrPlain(entity.job),
        school = decryptOrPlain(entity.school),
        gender = entity.gender,
        startDate = entity.startDate,
        endDate = entity.endDate,
        usesLocker = entity.usesLocker,
        lockerNumber = decryptOrPlain(entity.lockerNumber),
        motivation = decryptOrPlain(entity.motivation),
        goals = decryptOrPlain(entity.goals),
        notes = decryptOrPlain(entity.notes),
        workoutTime = decryptOrPlain(entity.workoutTime),
        address = decryptOrPlain(entity.address),
    )

    private fun decryptOrPlain(value: String): String {
        if (value.isBlank()) return ""
        return crypto.decrypt(value).ifBlank { value }
    }
}
