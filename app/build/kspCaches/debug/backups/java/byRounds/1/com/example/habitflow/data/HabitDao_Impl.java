package com.example.habitflow.data;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.EntityUpsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
import java.lang.Integer;
import java.lang.Long;
import java.lang.Object;
import java.lang.Override;
import java.lang.String;
import java.lang.SuppressWarnings;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Callable;
import javax.annotation.processing.Generated;
import kotlin.Unit;
import kotlin.coroutines.Continuation;
import kotlinx.coroutines.flow.Flow;

@Generated("androidx.room.RoomProcessor")
@SuppressWarnings({"unchecked", "deprecation"})
public final class HabitDao_Impl implements HabitDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<HabitEntry> __insertionAdapterOfHabitEntry;

  private final EntityDeletionOrUpdateAdapter<Habit> __deletionAdapterOfHabit;

  private final SharedSQLiteStatement __preparedStmtOfClearAll;

  private final SharedSQLiteStatement __preparedStmtOfClearEntry;

  private final EntityUpsertionAdapter<Habit> __upsertionAdapterOfHabit;

  public HabitDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfHabitEntry = new EntityInsertionAdapter<HabitEntry>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `HabitEntry` (`habitId`,`epochDay`,`status`,`completedAt`) VALUES (?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final HabitEntry entity) {
        statement.bindLong(1, entity.getHabitId());
        statement.bindLong(2, entity.getEpochDay());
        statement.bindLong(3, entity.getStatus());
        if (entity.getCompletedAt() == null) {
          statement.bindNull(4);
        } else {
          statement.bindLong(4, entity.getCompletedAt());
        }
      }
    };
    this.__deletionAdapterOfHabit = new EntityDeletionOrUpdateAdapter<Habit>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "DELETE FROM `Habit` WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Habit entity) {
        statement.bindLong(1, entity.getId());
      }
    };
    this.__preparedStmtOfClearAll = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM Habit";
        return _query;
      }
    };
    this.__preparedStmtOfClearEntry = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM HabitEntry WHERE habitId = ? AND epochDay = ?";
        return _query;
      }
    };
    this.__upsertionAdapterOfHabit = new EntityUpsertionAdapter<Habit>(new EntityInsertionAdapter<Habit>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT INTO `Habit` (`id`,`name`,`emoji`,`note`,`daysMask`,`reminderMinutes`,`createdEpochDay`,`archived`,`cue`,`identity`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Habit entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getEmoji());
        statement.bindString(4, entity.getNote());
        statement.bindLong(5, entity.getDaysMask());
        if (entity.getReminderMinutes() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getReminderMinutes());
        }
        statement.bindLong(7, entity.getCreatedEpochDay());
        final int _tmp = entity.getArchived() ? 1 : 0;
        statement.bindLong(8, _tmp);
        statement.bindString(9, entity.getCue());
        statement.bindString(10, entity.getIdentity());
      }
    }, new EntityDeletionOrUpdateAdapter<Habit>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE `Habit` SET `id` = ?,`name` = ?,`emoji` = ?,`note` = ?,`daysMask` = ?,`reminderMinutes` = ?,`createdEpochDay` = ?,`archived` = ?,`cue` = ?,`identity` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final Habit entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getName());
        statement.bindString(3, entity.getEmoji());
        statement.bindString(4, entity.getNote());
        statement.bindLong(5, entity.getDaysMask());
        if (entity.getReminderMinutes() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getReminderMinutes());
        }
        statement.bindLong(7, entity.getCreatedEpochDay());
        final int _tmp = entity.getArchived() ? 1 : 0;
        statement.bindLong(8, _tmp);
        statement.bindString(9, entity.getCue());
        statement.bindString(10, entity.getIdentity());
        statement.bindLong(11, entity.getId());
      }
    });
  }

  @Override
  public Object setEntry(final HabitEntry entry, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __insertionAdapterOfHabitEntry.insert(entry);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object delete(final Habit habit, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __deletionAdapterOfHabit.handle(habit);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object clearAll(final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearAll.acquire();
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfClearAll.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object clearEntry(final long id, final long day,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfClearEntry.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, day);
        try {
          __db.beginTransaction();
          try {
            _stmt.executeUpdateDelete();
            __db.setTransactionSuccessful();
            return Unit.INSTANCE;
          } finally {
            __db.endTransaction();
          }
        } finally {
          __preparedStmtOfClearEntry.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object save(final Habit habit, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __upsertionAdapterOfHabit.upsertAndReturnId(habit);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<Habit>> observeHabits() {
    final String _sql = "SELECT * FROM Habit ORDER BY id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"Habit"}, new Callable<List<Habit>>() {
      @Override
      @NonNull
      public List<Habit> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfEmoji = CursorUtil.getColumnIndexOrThrow(_cursor, "emoji");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDaysMask = CursorUtil.getColumnIndexOrThrow(_cursor, "daysMask");
          final int _cursorIndexOfReminderMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutes");
          final int _cursorIndexOfCreatedEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "createdEpochDay");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCue = CursorUtil.getColumnIndexOrThrow(_cursor, "cue");
          final int _cursorIndexOfIdentity = CursorUtil.getColumnIndexOrThrow(_cursor, "identity");
          final List<Habit> _result = new ArrayList<Habit>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Habit _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpEmoji;
            _tmpEmoji = _cursor.getString(_cursorIndexOfEmoji);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final int _tmpDaysMask;
            _tmpDaysMask = _cursor.getInt(_cursorIndexOfDaysMask);
            final Integer _tmpReminderMinutes;
            if (_cursor.isNull(_cursorIndexOfReminderMinutes)) {
              _tmpReminderMinutes = null;
            } else {
              _tmpReminderMinutes = _cursor.getInt(_cursorIndexOfReminderMinutes);
            }
            final long _tmpCreatedEpochDay;
            _tmpCreatedEpochDay = _cursor.getLong(_cursorIndexOfCreatedEpochDay);
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final String _tmpCue;
            _tmpCue = _cursor.getString(_cursorIndexOfCue);
            final String _tmpIdentity;
            _tmpIdentity = _cursor.getString(_cursorIndexOfIdentity);
            _item = new Habit(_tmpId,_tmpName,_tmpEmoji,_tmpNote,_tmpDaysMask,_tmpReminderMinutes,_tmpCreatedEpochDay,_tmpArchived,_tmpCue,_tmpIdentity);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object allEntries(final Continuation<? super List<HabitEntry>> $completion) {
    final String _sql = "SELECT * FROM HabitEntry";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<HabitEntry>>() {
      @Override
      @NonNull
      public List<HabitEntry> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfHabitId = CursorUtil.getColumnIndexOrThrow(_cursor, "habitId");
          final int _cursorIndexOfEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "epochDay");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final List<HabitEntry> _result = new ArrayList<HabitEntry>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final HabitEntry _item;
            final long _tmpHabitId;
            _tmpHabitId = _cursor.getLong(_cursorIndexOfHabitId);
            final long _tmpEpochDay;
            _tmpEpochDay = _cursor.getLong(_cursorIndexOfEpochDay);
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            _item = new HabitEntry(_tmpHabitId,_tmpEpochDay,_tmpStatus,_tmpCompletedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<HabitEntry>> observeEntries() {
    final String _sql = "SELECT * FROM HabitEntry";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"HabitEntry"}, new Callable<List<HabitEntry>>() {
      @Override
      @NonNull
      public List<HabitEntry> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfHabitId = CursorUtil.getColumnIndexOrThrow(_cursor, "habitId");
          final int _cursorIndexOfEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "epochDay");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final List<HabitEntry> _result = new ArrayList<HabitEntry>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final HabitEntry _item;
            final long _tmpHabitId;
            _tmpHabitId = _cursor.getLong(_cursorIndexOfHabitId);
            final long _tmpEpochDay;
            _tmpEpochDay = _cursor.getLong(_cursorIndexOfEpochDay);
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            _item = new HabitEntry(_tmpHabitId,_tmpEpochDay,_tmpStatus,_tmpCompletedAt);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
        }
      }

      @Override
      protected void finalize() {
        _statement.release();
      }
    });
  }

  @Override
  public Object all(final Continuation<? super List<Habit>> $completion) {
    final String _sql = "SELECT * FROM Habit";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<List<Habit>>() {
      @Override
      @NonNull
      public List<Habit> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfEmoji = CursorUtil.getColumnIndexOrThrow(_cursor, "emoji");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDaysMask = CursorUtil.getColumnIndexOrThrow(_cursor, "daysMask");
          final int _cursorIndexOfReminderMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutes");
          final int _cursorIndexOfCreatedEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "createdEpochDay");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCue = CursorUtil.getColumnIndexOrThrow(_cursor, "cue");
          final int _cursorIndexOfIdentity = CursorUtil.getColumnIndexOrThrow(_cursor, "identity");
          final List<Habit> _result = new ArrayList<Habit>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final Habit _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpEmoji;
            _tmpEmoji = _cursor.getString(_cursorIndexOfEmoji);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final int _tmpDaysMask;
            _tmpDaysMask = _cursor.getInt(_cursorIndexOfDaysMask);
            final Integer _tmpReminderMinutes;
            if (_cursor.isNull(_cursorIndexOfReminderMinutes)) {
              _tmpReminderMinutes = null;
            } else {
              _tmpReminderMinutes = _cursor.getInt(_cursorIndexOfReminderMinutes);
            }
            final long _tmpCreatedEpochDay;
            _tmpCreatedEpochDay = _cursor.getLong(_cursorIndexOfCreatedEpochDay);
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final String _tmpCue;
            _tmpCue = _cursor.getString(_cursorIndexOfCue);
            final String _tmpIdentity;
            _tmpIdentity = _cursor.getString(_cursorIndexOfIdentity);
            _item = new Habit(_tmpId,_tmpName,_tmpEmoji,_tmpNote,_tmpDaysMask,_tmpReminderMinutes,_tmpCreatedEpochDay,_tmpArchived,_tmpCue,_tmpIdentity);
            _result.add(_item);
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object get(final long id, final Continuation<? super Habit> $completion) {
    final String _sql = "SELECT * FROM Habit WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<Habit>() {
      @Override
      @Nullable
      public Habit call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfName = CursorUtil.getColumnIndexOrThrow(_cursor, "name");
          final int _cursorIndexOfEmoji = CursorUtil.getColumnIndexOrThrow(_cursor, "emoji");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfDaysMask = CursorUtil.getColumnIndexOrThrow(_cursor, "daysMask");
          final int _cursorIndexOfReminderMinutes = CursorUtil.getColumnIndexOrThrow(_cursor, "reminderMinutes");
          final int _cursorIndexOfCreatedEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "createdEpochDay");
          final int _cursorIndexOfArchived = CursorUtil.getColumnIndexOrThrow(_cursor, "archived");
          final int _cursorIndexOfCue = CursorUtil.getColumnIndexOrThrow(_cursor, "cue");
          final int _cursorIndexOfIdentity = CursorUtil.getColumnIndexOrThrow(_cursor, "identity");
          final Habit _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpName;
            _tmpName = _cursor.getString(_cursorIndexOfName);
            final String _tmpEmoji;
            _tmpEmoji = _cursor.getString(_cursorIndexOfEmoji);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final int _tmpDaysMask;
            _tmpDaysMask = _cursor.getInt(_cursorIndexOfDaysMask);
            final Integer _tmpReminderMinutes;
            if (_cursor.isNull(_cursorIndexOfReminderMinutes)) {
              _tmpReminderMinutes = null;
            } else {
              _tmpReminderMinutes = _cursor.getInt(_cursorIndexOfReminderMinutes);
            }
            final long _tmpCreatedEpochDay;
            _tmpCreatedEpochDay = _cursor.getLong(_cursorIndexOfCreatedEpochDay);
            final boolean _tmpArchived;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfArchived);
            _tmpArchived = _tmp != 0;
            final String _tmpCue;
            _tmpCue = _cursor.getString(_cursorIndexOfCue);
            final String _tmpIdentity;
            _tmpIdentity = _cursor.getString(_cursorIndexOfIdentity);
            _result = new Habit(_tmpId,_tmpName,_tmpEmoji,_tmpNote,_tmpDaysMask,_tmpReminderMinutes,_tmpCreatedEpochDay,_tmpArchived,_tmpCue,_tmpIdentity);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @Override
  public Object entry(final long id, final long day,
      final Continuation<? super HabitEntry> $completion) {
    final String _sql = "SELECT * FROM HabitEntry WHERE habitId = ? AND epochDay = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 2);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    _argIndex = 2;
    _statement.bindLong(_argIndex, day);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<HabitEntry>() {
      @Override
      @Nullable
      public HabitEntry call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfHabitId = CursorUtil.getColumnIndexOrThrow(_cursor, "habitId");
          final int _cursorIndexOfEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "epochDay");
          final int _cursorIndexOfStatus = CursorUtil.getColumnIndexOrThrow(_cursor, "status");
          final int _cursorIndexOfCompletedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "completedAt");
          final HabitEntry _result;
          if (_cursor.moveToFirst()) {
            final long _tmpHabitId;
            _tmpHabitId = _cursor.getLong(_cursorIndexOfHabitId);
            final long _tmpEpochDay;
            _tmpEpochDay = _cursor.getLong(_cursorIndexOfEpochDay);
            final int _tmpStatus;
            _tmpStatus = _cursor.getInt(_cursorIndexOfStatus);
            final Long _tmpCompletedAt;
            if (_cursor.isNull(_cursorIndexOfCompletedAt)) {
              _tmpCompletedAt = null;
            } else {
              _tmpCompletedAt = _cursor.getLong(_cursorIndexOfCompletedAt);
            }
            _result = new HabitEntry(_tmpHabitId,_tmpEpochDay,_tmpStatus,_tmpCompletedAt);
          } else {
            _result = null;
          }
          return _result;
        } finally {
          _cursor.close();
          _statement.release();
        }
      }
    }, $completion);
  }

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
