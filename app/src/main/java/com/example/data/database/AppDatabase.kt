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
    version = 15,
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
         * Ensures standard construction job designations exist on a clean install
         * so contractors can immediately register workers/supervisors across all trades.
         * Contains ZERO demo users, projects, clients, attendance, or financial records.
         */
        suspend fun ensureDefaultDesignations(dao: ProjectKhataDao) {
            initMutex.withLock {
                withContext(Dispatchers.IO) {
                    val defaultDesignations = listOf(
                        DesignationEntity("desig_1", "হেড মিস্ত্রি / ফোরম্যান", "Head Mason / Foreman", 1200.0, 170.0, 0.5),
                        DesignationEntity("desig_2", "সিনিয়র রাজমিস্ত্রি", "Senior Mason", 1050.0, 150.0, 0.5),
                        DesignationEntity("desig_3", "রাজমিস্ত্রি (Mason)", "Mason", 950.0, 140.0, 0.5),
                        DesignationEntity("desig_4", "রডবাইন্ডার / রড মিস্ত্রি", "Rod Binder", 900.0, 130.0, 0.5),
                        DesignationEntity("desig_5", "শাটারিং কার্পেন্টার", "Shuttering Carpenter", 950.0, 140.0, 0.5),
                        DesignationEntity("desig_6", "জোগালি / হেল্পার", "Helper", 650.0, 90.0, 0.5),
                        DesignationEntity("desig_7", "ইলেকট্রিশিয়ান", "Electrician", 1000.0, 150.0, 0.5),
                        DesignationEntity("desig_8", "প্লাম্বার / স্যানিটারি মিস্ত্রি", "Plumber", 1000.0, 150.0, 0.5),
                        DesignationEntity("desig_9", "টাইলস মিস্ত্রি", "Tiles Mason", 1050.0, 150.0, 0.5),
                        DesignationEntity("desig_10", "পেইন্টার / রঙ মিস্ত্রি", "Painter", 850.0, 120.0, 0.5),
                        DesignationEntity("desig_11", "গ্রিল ও ওয়েল্ডিং মিস্ত্রি", "Welder / Grill Maker", 950.0, 140.0, 0.5),
                        DesignationEntity("desig_12", "থাই-অ্যালুমিনিয়াম মিস্ত্রি", "Thai-Aluminum Fitter", 1000.0, 150.0, 0.5),
                        DesignationEntity("desig_13", "মাটি কাটা ও ঢালাই শ্রমিক", "Earthwork & Casting Labor", 700.0, 100.0, 0.5),
                        DesignationEntity("desig_14", "সাইট সুপারভাইজার", "Site Supervisor", 1300.0, 180.0, 0.5),
                        DesignationEntity("desig_15", "সহকারী সুপারভাইজার", "Assistant Supervisor", 1000.0, 140.0, 0.5)
                    )
                    val existingCount = dao.getDesignationCountSync()
                    if (existingCount == 0) {
                        defaultDesignations.forEach { dao.insertDesignation(it) }
                    } else {
                        // Top up newly introduced standard designations (desig_7..desig_15) on existing installs
                        defaultDesignations.drop(6).forEach { desig ->
                            if (dao.getDesignationById(desig.id) == null) {
                                dao.insertDesignation(desig)
                            }
                        }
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
