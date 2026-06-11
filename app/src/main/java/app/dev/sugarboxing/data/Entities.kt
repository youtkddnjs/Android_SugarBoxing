package app.dev.sugarboxing.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "members")
data class MemberEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val photoUri: String = "",
    val name: String = "",
    val birthDate: String = "",
    val age: Int = 0,
    val phone: String = "",
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val job: String = "",
    val school: String = "",
    val gender: String = "남",
    val startDate: String = "",
    val endDate: String = "",
    val usesLocker: Boolean = false,
    val lockerNumber: String = "",
    val motivation: String = "",
    val goals: String = "",
    val notes: String = "",
    val workoutTime: String = "",
    val address: String = "",
    val registeredAt: Long = System.currentTimeMillis(),
)

@Entity(tableName = "combinations")
data class CombinationEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val date: String = "",
    val content: String = "",
    val createdAt: Long = System.currentTimeMillis(),
)

data class Member(
    val id: Long = 0,
    val photoUri: String = "",
    val name: String = "",
    val birthDate: String = "",
    val age: Int = 0,
    val phone: String = "",
    val emergencyName: String = "",
    val emergencyPhone: String = "",
    val job: String = "",
    val school: String = "",
    val gender: String = "남",
    val startDate: String = "",
    val endDate: String = "",
    val usesLocker: Boolean = false,
    val lockerNumber: String = "",
    val motivation: String = "",
    val goals: String = "",
    val notes: String = "",
    val workoutTime: String = "",
    val address: String = "",
)
