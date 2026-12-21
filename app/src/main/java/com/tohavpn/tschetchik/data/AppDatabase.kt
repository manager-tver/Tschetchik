package com.tohavpn.tschetchik.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Relation
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.Update
import com.tohavpn.tschetchik.domain.ServiceSchedule
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "services")
data class ServiceEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String,
    val hasMeter: Boolean,
    val enabled: Boolean = true,
    val sortOrder: Int = 0,
    val recordStartDay: Int = 25,
    val recordEndDay: Int = 25,
    val recordReminderEnabled: Boolean = true,
    val payStartDay: Int = 12,
    val payEndDay: Int = 15,
    val payReminderEnabled: Boolean = true,
) {
    fun toSchedule(): ServiceSchedule = ServiceSchedule(
        id = id,
        name = name,
        hasMeter = hasMeter,
        enabled = enabled,
        recordReminderEnabled = recordReminderEnabled,
        recordStartDay = recordStartDay,
        recordEndDay = recordEndDay,
        payReminderEnabled = payReminderEnabled,
        payStartDay = payStartDay,
        payEndDay = payEndDay,
    )
}

@Entity(
    tableName = "meters",
    foreignKeys = [ForeignKey(
        entity = ServiceEntity::class,
        parentColumns = ["id"],
        childColumns = ["serviceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index("serviceId")],
)
data class MeterEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: Long,
    val name: String,
    val sortOrder: Int = 0,
)

@Entity(
    tableName = "readings",
    foreignKeys = [ForeignKey(
        entity = MeterEntity::class,
        parentColumns = ["id"],
        childColumns = ["meterId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["meterId", "yearMonth"], unique = true)],
)
data class ReadingEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val meterId: Long,
    /** "2026-12" */
    val yearMonth: String,
    val value: Double,
    /** Absolute path inside app-private storage, or null. Local only. */
    val photoPath: String? = null,
    /** ISO date when the reading was entered, e.g. "2026-12-20". */
    val enteredDate: String = "",
)

@Entity(
    tableName = "payments",
    foreignKeys = [ForeignKey(
        entity = ServiceEntity::class,
        parentColumns = ["id"],
        childColumns = ["serviceId"],
        onDelete = ForeignKey.CASCADE,
    )],
    indices = [Index(value = ["serviceId", "yearMonth"], unique = true)],
)
data class PaymentEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val serviceId: Long,
    /** "2026-12" */
    val yearMonth: String,
    val paid: Boolean = false,
    val paidDate: String? = null,
)

data class ServiceWithMeters(
    @Embedded val service: ServiceEntity,
    @Relation(parentColumn = "id", entityColumn = "serviceId")
    val meters: List<MeterEntity>,
)

@Dao
interface ServiceDao {
    @Transaction
    @Query("SELECT * FROM services ORDER BY sortOrder ASC, id ASC")
    fun observeWithMeters(): Flow<List<ServiceWithMeters>>

    @Transaction
    @Query("SELECT * FROM services ORDER BY sortOrder ASC, id ASC")
    suspend fun getAllWithMeters(): List<ServiceWithMeters>

    @Query("SELECT COUNT(*) FROM services")
    suspend fun count(): Int

    @Query("SELECT COALESCE(MAX(sortOrder), -1) FROM services")
    suspend fun maxSortOrder(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(service: ServiceEntity): Long

    @Update
    suspend fun update(service: ServiceEntity)

    @Query("DELETE FROM services WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface MeterDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insert(meter: MeterEntity): Long

    @Update
    suspend fun update(meter: MeterEntity)

    @Query("DELETE FROM meters WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("SELECT * FROM meters WHERE serviceId = :serviceId ORDER BY sortOrder ASC, id ASC")
    suspend fun getByService(serviceId: Long): List<MeterEntity>

    @Query("SELECT COUNT(*) FROM meters WHERE serviceId = :serviceId")
    suspend fun countByService(serviceId: Long): Int
}

@Dao
interface ReadingDao {
    @Query("SELECT * FROM readings ORDER BY meterId ASC, yearMonth ASC")
    fun observeAll(): Flow<List<ReadingEntity>>

    @Query("SELECT * FROM readings")
    suspend fun getAll(): List<ReadingEntity>

    @Query("SELECT * FROM readings WHERE meterId = :meterId AND yearMonth = :yearMonth LIMIT 1")
    suspend fun getForMeterMonth(meterId: Long, yearMonth: String): ReadingEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(reading: ReadingEntity)

    @Query("DELETE FROM readings WHERE meterId IN (:meterIds) AND yearMonth = :yearMonth")
    suspend fun deleteForMonth(meterIds: List<Long>, yearMonth: String)
}

@Dao
interface PaymentDao {
    @Query("SELECT * FROM payments ORDER BY serviceId ASC, yearMonth ASC")
    fun observeAll(): Flow<List<PaymentEntity>>

    @Query("SELECT * FROM payments")
    suspend fun getAll(): List<PaymentEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(payment: PaymentEntity)
}

@Database(
    entities = [ServiceEntity::class, MeterEntity::class, ReadingEntity::class, PaymentEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun serviceDao(): ServiceDao
    abstract fun meterDao(): MeterDao
    abstract fun readingDao(): ReadingDao
    abstract fun paymentDao(): PaymentDao

    companion object {
        @Volatile
        private var instance: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "tschetchik.db",
                ).build().also { instance = it }
            }
    }
}
