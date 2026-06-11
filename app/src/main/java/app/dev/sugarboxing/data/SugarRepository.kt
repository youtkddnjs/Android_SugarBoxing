package app.dev.sugarboxing.data

import android.content.Context
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class SugarRepository(context: Context) {
    private val dao = SugarDatabase.get(context).sugarDao()
    private val crypto = CryptoManager()

    val members: Flow<List<Member>> = dao.observeMembers().map { list -> list.map(::decrypt) }
    val combinations: Flow<List<CombinationEntity>> = dao.observeCombinations()

    suspend fun saveMember(member: Member) {
        dao.saveMember(encrypt(member))
    }

    suspend fun addCombination(content: String) {
        dao.saveCombination(
            CombinationEntity(
                date = java.time.LocalDate.now().toString(),
                content = crypto.encrypt(content.trim())
            )
        )
    }

    suspend fun membersForReminder(): List<Member> = dao.getMembers().map(::decrypt)

    fun decryptCombination(entity: CombinationEntity): CombinationEntity =
        entity.copy(content = crypto.decrypt(entity.content))

    private fun encrypt(member: Member): MemberEntity = MemberEntity(
        id = member.id,
        photoUri = member.photoUri,
        name = crypto.encrypt(member.name),
        birthDate = crypto.encrypt(member.birthDate),
        age = member.age,
        phone = crypto.encrypt(member.phone),
        emergencyName = crypto.encrypt(member.emergencyName),
        emergencyPhone = crypto.encrypt(member.emergencyPhone),
        job = crypto.encrypt(member.job),
        school = crypto.encrypt(member.school),
        gender = member.gender,
        startDate = member.startDate,
        endDate = member.endDate,
        usesLocker = member.usesLocker,
        lockerNumber = crypto.encrypt(member.lockerNumber),
        motivation = crypto.encrypt(member.motivation),
        goals = crypto.encrypt(member.goals),
        notes = crypto.encrypt(member.notes),
        workoutTime = crypto.encrypt(member.workoutTime),
        address = crypto.encrypt(member.address),
    )

    private fun decrypt(entity: MemberEntity): Member = Member(
        id = entity.id,
        photoUri = entity.photoUri,
        name = crypto.decrypt(entity.name),
        birthDate = crypto.decrypt(entity.birthDate),
        age = entity.age,
        phone = crypto.decrypt(entity.phone),
        emergencyName = crypto.decrypt(entity.emergencyName),
        emergencyPhone = crypto.decrypt(entity.emergencyPhone),
        job = crypto.decrypt(entity.job),
        school = crypto.decrypt(entity.school),
        gender = entity.gender,
        startDate = entity.startDate,
        endDate = entity.endDate,
        usesLocker = entity.usesLocker,
        lockerNumber = crypto.decrypt(entity.lockerNumber),
        motivation = crypto.decrypt(entity.motivation),
        goals = crypto.decrypt(entity.goals),
        notes = crypto.decrypt(entity.notes),
        workoutTime = crypto.decrypt(entity.workoutTime),
        address = crypto.decrypt(entity.address),
    )
}
