package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CompanyEntity::class,
        BankAccountEntity::class,
        CustomerEntity::class,
        ProductEntity::class,
        InvoiceEntity::class,
        InvoiceItemEntity::class,
        InvoiceChargeEntity::class,
        PaymentEntity::class,
        QuotationEntity::class,
        QuotationItemEntity::class,
        AdjustmentNoteEntity::class,
        RecurringInvoiceEntity::class,
        AuditLogEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class InvoiceStudioDatabase : RoomDatabase() {
    abstract fun dao(): InvoiceStudioDao

    companion object {
        @Volatile
        private var INSTANCE: InvoiceStudioDatabase? = null

        fun getInstance(context: Context): InvoiceStudioDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    InvoiceStudioDatabase::class.java,
                    "invoice_studio.db"
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
