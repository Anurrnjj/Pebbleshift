package com.example.habitflow.data;

import androidx.annotation.NonNull;
import androidx.room.DatabaseConfiguration;
import androidx.room.InvalidationTracker;
import androidx.room.RoomDatabase;
import androidx.room.RoomOpenHelper;
import androidx.room.migration.AutoMigrationSpec;
import androidx.room.migration.Migration;
import androidx.room.util.DBUtil;
import androidx.room.util.TableInfo;
import androidx.sqlite.db.SupportSQLiteDatabase;
import androidx.sqlite.db.SupportSQLiteOpenHelper;
import java.lang.Class;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import javax.annotation.processing.Generated;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class AppDatabase_Impl extends AppDatabase {
  private volatile HabitDao _habitDao;

  private volatile TaskDao _taskDao;

  private volatile ReaderDao _readerDao;

  @Override
  @NonNull
  protected SupportSQLiteOpenHelper createOpenHelper(@NonNull final DatabaseConfiguration config) {
    final SupportSQLiteOpenHelper.Callback _openCallback = new RoomOpenHelper(config, new RoomOpenHelper.Delegate(7) {
      @Override
      public void createAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("CREATE TABLE IF NOT EXISTS `Habit` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `name` TEXT NOT NULL, `emoji` TEXT NOT NULL, `note` TEXT NOT NULL, `daysMask` INTEGER NOT NULL, `reminderMinutes` INTEGER, `createdEpochDay` INTEGER NOT NULL, `archived` INTEGER NOT NULL DEFAULT 0, `cue` TEXT NOT NULL DEFAULT '', `identity` TEXT NOT NULL DEFAULT '')");
        db.execSQL("CREATE TABLE IF NOT EXISTS `HabitEntry` (`habitId` INTEGER NOT NULL, `epochDay` INTEGER NOT NULL, `status` INTEGER NOT NULL, `completedAt` INTEGER, PRIMARY KEY(`habitId`, `epochDay`), FOREIGN KEY(`habitId`) REFERENCES `Habit`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_HabitEntry_habitId` ON `HabitEntry` (`habitId`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `Task` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `completed` INTEGER NOT NULL, `dueAt` INTEGER, `reminderAt` INTEGER, `createdEpochDay` INTEGER NOT NULL DEFAULT 0, `completedAt` INTEGER)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `PdfBook` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `title` TEXT NOT NULL, `fileName` TEXT NOT NULL, `storagePath` TEXT NOT NULL, `coverPath` TEXT, `pageCount` INTEGER NOT NULL, `currentPage` INTEGER NOT NULL, `fileSizeBytes` INTEGER NOT NULL, `addedAt` INTEGER NOT NULL, `lastReadAt` INTEGER NOT NULL, `totalReadSeconds` INTEGER NOT NULL, `bookmarkedPages` TEXT NOT NULL)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `BookAnnotation` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER NOT NULL, `pageIndex` INTEGER NOT NULL, `kind` INTEGER NOT NULL, `shape` INTEGER NOT NULL, `left` REAL NOT NULL, `top` REAL NOT NULL, `right` REAL NOT NULL, `bottom` REAL NOT NULL, `colorArgb` INTEGER NOT NULL, `note` TEXT NOT NULL, `createdAt` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `PdfBook`(`id`) ON UPDATE NO ACTION ON DELETE CASCADE )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_BookAnnotation_bookId` ON `BookAnnotation` (`bookId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_BookAnnotation_bookId_pageIndex` ON `BookAnnotation` (`bookId`, `pageIndex`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS `ReadingSession` (`id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, `bookId` INTEGER, `bookTitle` TEXT NOT NULL, `epochDay` INTEGER NOT NULL, `durationSeconds` INTEGER NOT NULL, `targetSeconds` INTEGER, `completedGoal` INTEGER NOT NULL, `pagesRead` INTEGER NOT NULL, `endedAt` INTEGER NOT NULL, FOREIGN KEY(`bookId`) REFERENCES `PdfBook`(`id`) ON UPDATE NO ACTION ON DELETE SET NULL )");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ReadingSession_bookId` ON `ReadingSession` (`bookId`)");
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_ReadingSession_epochDay` ON `ReadingSession` (`epochDay`)");
        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)");
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, '7a7a11b3fdd005223c1f9305bd5cd9bf')");
      }

      @Override
      public void dropAllTables(@NonNull final SupportSQLiteDatabase db) {
        db.execSQL("DROP TABLE IF EXISTS `Habit`");
        db.execSQL("DROP TABLE IF EXISTS `HabitEntry`");
        db.execSQL("DROP TABLE IF EXISTS `Task`");
        db.execSQL("DROP TABLE IF EXISTS `PdfBook`");
        db.execSQL("DROP TABLE IF EXISTS `BookAnnotation`");
        db.execSQL("DROP TABLE IF EXISTS `ReadingSession`");
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onDestructiveMigration(db);
          }
        }
      }

      @Override
      public void onCreate(@NonNull final SupportSQLiteDatabase db) {
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onCreate(db);
          }
        }
      }

      @Override
      public void onOpen(@NonNull final SupportSQLiteDatabase db) {
        mDatabase = db;
        db.execSQL("PRAGMA foreign_keys = ON");
        internalInitInvalidationTracker(db);
        final List<? extends RoomDatabase.Callback> _callbacks = mCallbacks;
        if (_callbacks != null) {
          for (RoomDatabase.Callback _callback : _callbacks) {
            _callback.onOpen(db);
          }
        }
      }

      @Override
      public void onPreMigrate(@NonNull final SupportSQLiteDatabase db) {
        DBUtil.dropFtsSyncTriggers(db);
      }

      @Override
      public void onPostMigrate(@NonNull final SupportSQLiteDatabase db) {
      }

      @Override
      @NonNull
      public RoomOpenHelper.ValidationResult onValidateSchema(
          @NonNull final SupportSQLiteDatabase db) {
        final HashMap<String, TableInfo.Column> _columnsHabit = new HashMap<String, TableInfo.Column>(10);
        _columnsHabit.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("name", new TableInfo.Column("name", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("emoji", new TableInfo.Column("emoji", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("daysMask", new TableInfo.Column("daysMask", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("reminderMinutes", new TableInfo.Column("reminderMinutes", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("createdEpochDay", new TableInfo.Column("createdEpochDay", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("archived", new TableInfo.Column("archived", "INTEGER", true, 0, "0", TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("cue", new TableInfo.Column("cue", "TEXT", true, 0, "''", TableInfo.CREATED_FROM_ENTITY));
        _columnsHabit.put("identity", new TableInfo.Column("identity", "TEXT", true, 0, "''", TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysHabit = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesHabit = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoHabit = new TableInfo("Habit", _columnsHabit, _foreignKeysHabit, _indicesHabit);
        final TableInfo _existingHabit = TableInfo.read(db, "Habit");
        if (!_infoHabit.equals(_existingHabit)) {
          return new RoomOpenHelper.ValidationResult(false, "Habit(com.example.habitflow.data.Habit).\n"
                  + " Expected:\n" + _infoHabit + "\n"
                  + " Found:\n" + _existingHabit);
        }
        final HashMap<String, TableInfo.Column> _columnsHabitEntry = new HashMap<String, TableInfo.Column>(4);
        _columnsHabitEntry.put("habitId", new TableInfo.Column("habitId", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitEntry.put("epochDay", new TableInfo.Column("epochDay", "INTEGER", true, 2, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitEntry.put("status", new TableInfo.Column("status", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsHabitEntry.put("completedAt", new TableInfo.Column("completedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysHabitEntry = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysHabitEntry.add(new TableInfo.ForeignKey("Habit", "CASCADE", "NO ACTION", Arrays.asList("habitId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesHabitEntry = new HashSet<TableInfo.Index>(1);
        _indicesHabitEntry.add(new TableInfo.Index("index_HabitEntry_habitId", false, Arrays.asList("habitId"), Arrays.asList("ASC")));
        final TableInfo _infoHabitEntry = new TableInfo("HabitEntry", _columnsHabitEntry, _foreignKeysHabitEntry, _indicesHabitEntry);
        final TableInfo _existingHabitEntry = TableInfo.read(db, "HabitEntry");
        if (!_infoHabitEntry.equals(_existingHabitEntry)) {
          return new RoomOpenHelper.ValidationResult(false, "HabitEntry(com.example.habitflow.data.HabitEntry).\n"
                  + " Expected:\n" + _infoHabitEntry + "\n"
                  + " Found:\n" + _existingHabitEntry);
        }
        final HashMap<String, TableInfo.Column> _columnsTask = new HashMap<String, TableInfo.Column>(7);
        _columnsTask.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTask.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTask.put("completed", new TableInfo.Column("completed", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTask.put("dueAt", new TableInfo.Column("dueAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTask.put("reminderAt", new TableInfo.Column("reminderAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsTask.put("createdEpochDay", new TableInfo.Column("createdEpochDay", "INTEGER", true, 0, "0", TableInfo.CREATED_FROM_ENTITY));
        _columnsTask.put("completedAt", new TableInfo.Column("completedAt", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysTask = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesTask = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoTask = new TableInfo("Task", _columnsTask, _foreignKeysTask, _indicesTask);
        final TableInfo _existingTask = TableInfo.read(db, "Task");
        if (!_infoTask.equals(_existingTask)) {
          return new RoomOpenHelper.ValidationResult(false, "Task(com.example.habitflow.data.Task).\n"
                  + " Expected:\n" + _infoTask + "\n"
                  + " Found:\n" + _existingTask);
        }
        final HashMap<String, TableInfo.Column> _columnsPdfBook = new HashMap<String, TableInfo.Column>(12);
        _columnsPdfBook.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("title", new TableInfo.Column("title", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("fileName", new TableInfo.Column("fileName", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("storagePath", new TableInfo.Column("storagePath", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("coverPath", new TableInfo.Column("coverPath", "TEXT", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("pageCount", new TableInfo.Column("pageCount", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("currentPage", new TableInfo.Column("currentPage", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("fileSizeBytes", new TableInfo.Column("fileSizeBytes", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("addedAt", new TableInfo.Column("addedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("lastReadAt", new TableInfo.Column("lastReadAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("totalReadSeconds", new TableInfo.Column("totalReadSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsPdfBook.put("bookmarkedPages", new TableInfo.Column("bookmarkedPages", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysPdfBook = new HashSet<TableInfo.ForeignKey>(0);
        final HashSet<TableInfo.Index> _indicesPdfBook = new HashSet<TableInfo.Index>(0);
        final TableInfo _infoPdfBook = new TableInfo("PdfBook", _columnsPdfBook, _foreignKeysPdfBook, _indicesPdfBook);
        final TableInfo _existingPdfBook = TableInfo.read(db, "PdfBook");
        if (!_infoPdfBook.equals(_existingPdfBook)) {
          return new RoomOpenHelper.ValidationResult(false, "PdfBook(com.example.habitflow.data.PdfBook).\n"
                  + " Expected:\n" + _infoPdfBook + "\n"
                  + " Found:\n" + _existingPdfBook);
        }
        final HashMap<String, TableInfo.Column> _columnsBookAnnotation = new HashMap<String, TableInfo.Column>(12);
        _columnsBookAnnotation.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("bookId", new TableInfo.Column("bookId", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("pageIndex", new TableInfo.Column("pageIndex", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("kind", new TableInfo.Column("kind", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("shape", new TableInfo.Column("shape", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("left", new TableInfo.Column("left", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("top", new TableInfo.Column("top", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("right", new TableInfo.Column("right", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("bottom", new TableInfo.Column("bottom", "REAL", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("colorArgb", new TableInfo.Column("colorArgb", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("note", new TableInfo.Column("note", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsBookAnnotation.put("createdAt", new TableInfo.Column("createdAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysBookAnnotation = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysBookAnnotation.add(new TableInfo.ForeignKey("PdfBook", "CASCADE", "NO ACTION", Arrays.asList("bookId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesBookAnnotation = new HashSet<TableInfo.Index>(2);
        _indicesBookAnnotation.add(new TableInfo.Index("index_BookAnnotation_bookId", false, Arrays.asList("bookId"), Arrays.asList("ASC")));
        _indicesBookAnnotation.add(new TableInfo.Index("index_BookAnnotation_bookId_pageIndex", false, Arrays.asList("bookId", "pageIndex"), Arrays.asList("ASC", "ASC")));
        final TableInfo _infoBookAnnotation = new TableInfo("BookAnnotation", _columnsBookAnnotation, _foreignKeysBookAnnotation, _indicesBookAnnotation);
        final TableInfo _existingBookAnnotation = TableInfo.read(db, "BookAnnotation");
        if (!_infoBookAnnotation.equals(_existingBookAnnotation)) {
          return new RoomOpenHelper.ValidationResult(false, "BookAnnotation(com.example.habitflow.data.BookAnnotation).\n"
                  + " Expected:\n" + _infoBookAnnotation + "\n"
                  + " Found:\n" + _existingBookAnnotation);
        }
        final HashMap<String, TableInfo.Column> _columnsReadingSession = new HashMap<String, TableInfo.Column>(9);
        _columnsReadingSession.put("id", new TableInfo.Column("id", "INTEGER", true, 1, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("bookId", new TableInfo.Column("bookId", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("bookTitle", new TableInfo.Column("bookTitle", "TEXT", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("epochDay", new TableInfo.Column("epochDay", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("durationSeconds", new TableInfo.Column("durationSeconds", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("targetSeconds", new TableInfo.Column("targetSeconds", "INTEGER", false, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("completedGoal", new TableInfo.Column("completedGoal", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("pagesRead", new TableInfo.Column("pagesRead", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        _columnsReadingSession.put("endedAt", new TableInfo.Column("endedAt", "INTEGER", true, 0, null, TableInfo.CREATED_FROM_ENTITY));
        final HashSet<TableInfo.ForeignKey> _foreignKeysReadingSession = new HashSet<TableInfo.ForeignKey>(1);
        _foreignKeysReadingSession.add(new TableInfo.ForeignKey("PdfBook", "SET NULL", "NO ACTION", Arrays.asList("bookId"), Arrays.asList("id")));
        final HashSet<TableInfo.Index> _indicesReadingSession = new HashSet<TableInfo.Index>(2);
        _indicesReadingSession.add(new TableInfo.Index("index_ReadingSession_bookId", false, Arrays.asList("bookId"), Arrays.asList("ASC")));
        _indicesReadingSession.add(new TableInfo.Index("index_ReadingSession_epochDay", false, Arrays.asList("epochDay"), Arrays.asList("ASC")));
        final TableInfo _infoReadingSession = new TableInfo("ReadingSession", _columnsReadingSession, _foreignKeysReadingSession, _indicesReadingSession);
        final TableInfo _existingReadingSession = TableInfo.read(db, "ReadingSession");
        if (!_infoReadingSession.equals(_existingReadingSession)) {
          return new RoomOpenHelper.ValidationResult(false, "ReadingSession(com.example.habitflow.data.ReadingSession).\n"
                  + " Expected:\n" + _infoReadingSession + "\n"
                  + " Found:\n" + _existingReadingSession);
        }
        return new RoomOpenHelper.ValidationResult(true, null);
      }
    }, "7a7a11b3fdd005223c1f9305bd5cd9bf", "f047f788893207058273bee9ab12606b");
    final SupportSQLiteOpenHelper.Configuration _sqliteConfig = SupportSQLiteOpenHelper.Configuration.builder(config.context).name(config.name).callback(_openCallback).build();
    final SupportSQLiteOpenHelper _helper = config.sqliteOpenHelperFactory.create(_sqliteConfig);
    return _helper;
  }

  @Override
  @NonNull
  protected InvalidationTracker createInvalidationTracker() {
    final HashMap<String, String> _shadowTablesMap = new HashMap<String, String>(0);
    final HashMap<String, Set<String>> _viewTables = new HashMap<String, Set<String>>(0);
    return new InvalidationTracker(this, _shadowTablesMap, _viewTables, "Habit","HabitEntry","Task","PdfBook","BookAnnotation","ReadingSession");
  }

  @Override
  public void clearAllTables() {
    super.assertNotMainThread();
    final SupportSQLiteDatabase _db = super.getOpenHelper().getWritableDatabase();
    final boolean _supportsDeferForeignKeys = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.LOLLIPOP;
    try {
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = FALSE");
      }
      super.beginTransaction();
      if (_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA defer_foreign_keys = TRUE");
      }
      _db.execSQL("DELETE FROM `Habit`");
      _db.execSQL("DELETE FROM `HabitEntry`");
      _db.execSQL("DELETE FROM `Task`");
      _db.execSQL("DELETE FROM `PdfBook`");
      _db.execSQL("DELETE FROM `BookAnnotation`");
      _db.execSQL("DELETE FROM `ReadingSession`");
      super.setTransactionSuccessful();
    } finally {
      super.endTransaction();
      if (!_supportsDeferForeignKeys) {
        _db.execSQL("PRAGMA foreign_keys = TRUE");
      }
      _db.query("PRAGMA wal_checkpoint(FULL)").close();
      if (!_db.inTransaction()) {
        _db.execSQL("VACUUM");
      }
    }
  }

  @Override
  @NonNull
  protected Map<Class<?>, List<Class<?>>> getRequiredTypeConverters() {
    final HashMap<Class<?>, List<Class<?>>> _typeConvertersMap = new HashMap<Class<?>, List<Class<?>>>();
    _typeConvertersMap.put(HabitDao.class, HabitDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(TaskDao.class, TaskDao_Impl.getRequiredConverters());
    _typeConvertersMap.put(ReaderDao.class, ReaderDao_Impl.getRequiredConverters());
    return _typeConvertersMap;
  }

  @Override
  @NonNull
  public Set<Class<? extends AutoMigrationSpec>> getRequiredAutoMigrationSpecs() {
    final HashSet<Class<? extends AutoMigrationSpec>> _autoMigrationSpecsSet = new HashSet<Class<? extends AutoMigrationSpec>>();
    return _autoMigrationSpecsSet;
  }

  @Override
  @NonNull
  public List<Migration> getAutoMigrations(
      @NonNull final Map<Class<? extends AutoMigrationSpec>, AutoMigrationSpec> autoMigrationSpecs) {
    final List<Migration> _autoMigrations = new ArrayList<Migration>();
    return _autoMigrations;
  }

  @Override
  public HabitDao habits() {
    if (_habitDao != null) {
      return _habitDao;
    } else {
      synchronized(this) {
        if(_habitDao == null) {
          _habitDao = new HabitDao_Impl(this);
        }
        return _habitDao;
      }
    }
  }

  @Override
  public TaskDao tasks() {
    if (_taskDao != null) {
      return _taskDao;
    } else {
      synchronized(this) {
        if(_taskDao == null) {
          _taskDao = new TaskDao_Impl(this);
        }
        return _taskDao;
      }
    }
  }

  @Override
  public ReaderDao reader() {
    if (_readerDao != null) {
      return _readerDao;
    } else {
      synchronized(this) {
        if(_readerDao == null) {
          _readerDao = new ReaderDao_Impl(this);
        }
        return _readerDao;
      }
    }
  }
}
