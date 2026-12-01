package com.example.data.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.dao.ProjectKhataDao
import com.example.data.model.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

@Database(
    entities = [
        OrganizationEntity::class,
        ProjectEntity::class,
        ClientEntity::class,
        DesignationEntity::class,
        WorkerEntity::class,
        DailyEntryEntity::class,
        AttendanceEntity::class,
        PaymentEntity::class,
        PaymentAllocationEntity::class,
        MaterialEntity::class,
        SiteExpenseEntity::class,
        ClientPaymentEntity::class,
        AuditLogEntity::class,
        BillLedgerEntity::class,
        AuthAccountEntity::class,
        com.example.data.local.Project::class,
        com.example.data.local.Worker::class
    ],
    version = 12,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun projectKhataDao(): ProjectKhataDao
    abstract fun projectDao(): com.example.data.local.ProjectDao
    abstract fun workerDao(): com.example.data.local.WorkerDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null
        private val initMutex = Mutex()

        fun getDatabase(context: Context, scope: CoroutineScope): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "project_khata.db"
                )
                    .fallbackToDestructiveMigration(true)
                    .addCallback(AppDatabaseCallback(scope))
                    .build()
                INSTANCE = instance
                instance
            }
        }

        /**
         * Ensures only standard construction job designations exist on a clean install
         * so contractors can immediately register workers/supervisors.
         * Contains ZERO demo users, projects, clients, attendance, or financial records.
         */
        suspend fun ensureDefaultDesignations(dao: ProjectKhataDao) {
            initMutex.withLock {
                withContext(Dispatchers.IO) {
                    if (dao.getDesignationCountSync() == 0) {
                        val defaultDesignations = listOf(
                            DesignationEntity("desig_1", "হেড মিস্ত্রি / ফোরম্যান", "Head Mason / Foreman", 1100.0, 160.0, 0.5),
                            DesignationEntity("desig_2", "রাজমিস্ত্রি (Mason)", "Mason", 950.0, 140.0, 0.5),
                            DesignationEntity("desig_3", "রডবাইন্ডার (Rod Binder)", "Rod Binder", 900.0, 130.0, 0.5),
                            DesignationEntity("desig_4", "শাটারিং কার্পেন্টার", "Shuttering Carpenter", 950.0, 140.0, 0.5),
                            DesignationEntity("desig_5", "জোগালি / হেল্পার", "Helper", 650.0, 90.0, 0.5),
                            DesignationEntity("desig_6", "সাইট সুপারভাইজার", "Site Supervisor", 1300.0, 180.0, 0.5)
                        )
                        defaultDesignations.forEach { dao.insertDesignation(it) }
                    }
                }
            }
        }
    }

    private class AppDatabaseCallback(
        private val scope: CoroutineScope
    ) : RoomDatabase.Callback() {
        override fun onCreate(db: SupportSQLiteDatabase) {
            super.onCreate(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    ensureDefaultDesignations(database.projectKhataDao())
                }
            }
        }

        override fun onDestructiveMigration(db: SupportSQLiteDatabase) {
            super.onDestructiveMigration(db)
            INSTANCE?.let { database ->
                scope.launch(Dispatchers.IO) {
                    ensureDefaultDesignations(database.projectKhataDao())
                }
            }
        }
    }
}
