package com.awasigogera.voicecalculator.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "bills", indices = [Index(value = ["number"], unique = true)])
data class BillEntity(
    @PrimaryKey val id: String,
    val number: String,
    val createdAt: Long,
    val updatedAt: Long,
    val revision: Long,
    val customer: String,
    val notes: String,
    val currency: String,
    val subtotal: String,
    val discount: String,
    val discountType: String,
    val grandTotal: String,
    val received: String,
    val balance: String,
    val direction: String,
    val saved: Boolean
)

@Entity(
    tableName = "bill_items",
    foreignKeys = [ForeignKey(
        entity = BillEntity::class, parentColumns = ["id"], childColumns = ["billId"],
        onDelete = ForeignKey.CASCADE
    )],
    indices = [Index(value = ["billId"])]
)
data class ItemEntity(
    @PrimaryKey val id: String,
    val billId: String,
    val position: Int,
    val name: String,
    val quantity: String,
    val unit: String,
    val customUnit: String,
    val mode: String,
    val unitPrice: String?,
    val lineTotal: String,
    val originalPhrase: String?
)

@Entity(tableName = "app_settings")
data class SettingsEntity(
    @PrimaryKey val id: Int = 1,
    val language: String,
    val currency: String,
    val digits: String,
    val speechModel: String?,
    val speechStatus: String
)

@Entity(tableName = "bill_number_counter")
data class BillNumberCounter(@PrimaryKey val id: Int = 1, val nextNumber: Long)

data class StoredBill(
    @Embedded val bill: BillEntity,
    @Relation(parentColumn = "id", entityColumn = "billId") val items: List<ItemEntity>
)

@Dao
interface BillingDao {
    @Transaction
    @Query("SELECT * FROM bills WHERE saved = 1 ORDER BY createdAt DESC, number DESC")
    fun history(): Flow<List<StoredBill>>

    @Query("SELECT * FROM bills WHERE id = :id")
    suspend fun find(id: String): BillEntity?

    @Upsert
    suspend fun writeBill(bill: BillEntity)

    @Insert
    suspend fun writeItems(items: List<ItemEntity>)

    @Query("DELETE FROM bill_items WHERE billId = :id")
    suspend fun clearItems(id: String)

    @Query("DELETE FROM bills WHERE id = :id AND revision = :revision")
    suspend fun delete(id: String, revision: Long): Int

    @Query("SELECT nextNumber FROM bill_number_counter WHERE id = 1")
    suspend fun nextNumber(): Long?

    @Upsert
    suspend fun writeNumber(counter: BillNumberCounter)

    @Query("SELECT * FROM app_settings WHERE id = 1")
    fun settings(): Flow<SettingsEntity?>

    @Upsert
    suspend fun writeSettings(settings: SettingsEntity)
}

@Database(entities = [BillEntity::class, ItemEntity::class, SettingsEntity::class, BillNumberCounter::class], version = 1)
abstract class BillingDatabase : RoomDatabase() {
    abstract fun billing(): BillingDao
}
