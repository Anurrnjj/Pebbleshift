package com.example.habitflow.data;

import android.database.Cursor;
import android.os.CancellationSignal;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.room.CoroutinesRoom;
import androidx.room.EntityDeletionOrUpdateAdapter;
import androidx.room.EntityInsertionAdapter;
import androidx.room.RoomDatabase;
import androidx.room.RoomSQLiteQuery;
import androidx.room.SharedSQLiteStatement;
import androidx.room.util.CursorUtil;
import androidx.room.util.DBUtil;
import androidx.sqlite.db.SupportSQLiteStatement;
import java.lang.Class;
import java.lang.Exception;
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
public final class ReaderDao_Impl implements ReaderDao {
  private final RoomDatabase __db;

  private final EntityInsertionAdapter<PdfBook> __insertionAdapterOfPdfBook;

  private final EntityInsertionAdapter<BookAnnotation> __insertionAdapterOfBookAnnotation;

  private final EntityInsertionAdapter<ReadingSession> __insertionAdapterOfReadingSession;

  private final EntityDeletionOrUpdateAdapter<BookAnnotation> __updateAdapterOfBookAnnotation;

  private final SharedSQLiteStatement __preparedStmtOfUpdateProgress;

  private final SharedSQLiteStatement __preparedStmtOfAddReadSeconds;

  private final SharedSQLiteStatement __preparedStmtOfUpdateBookmarks;

  private final SharedSQLiteStatement __preparedStmtOfRenameBook;

  private final SharedSQLiteStatement __preparedStmtOfDeleteBook;

  private final SharedSQLiteStatement __preparedStmtOfDeleteAnnotation;

  public ReaderDao_Impl(@NonNull final RoomDatabase __db) {
    this.__db = __db;
    this.__insertionAdapterOfPdfBook = new EntityInsertionAdapter<PdfBook>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `PdfBook` (`id`,`title`,`fileName`,`storagePath`,`coverPath`,`pageCount`,`currentPage`,`fileSizeBytes`,`addedAt`,`lastReadAt`,`totalReadSeconds`,`bookmarkedPages`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final PdfBook entity) {
        statement.bindLong(1, entity.getId());
        statement.bindString(2, entity.getTitle());
        statement.bindString(3, entity.getFileName());
        statement.bindString(4, entity.getStoragePath());
        if (entity.getCoverPath() == null) {
          statement.bindNull(5);
        } else {
          statement.bindString(5, entity.getCoverPath());
        }
        statement.bindLong(6, entity.getPageCount());
        statement.bindLong(7, entity.getCurrentPage());
        statement.bindLong(8, entity.getFileSizeBytes());
        statement.bindLong(9, entity.getAddedAt());
        statement.bindLong(10, entity.getLastReadAt());
        statement.bindLong(11, entity.getTotalReadSeconds());
        statement.bindString(12, entity.getBookmarkedPages());
      }
    };
    this.__insertionAdapterOfBookAnnotation = new EntityInsertionAdapter<BookAnnotation>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `BookAnnotation` (`id`,`bookId`,`pageIndex`,`kind`,`shape`,`left`,`top`,`right`,`bottom`,`colorArgb`,`note`,`createdAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BookAnnotation entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getBookId());
        statement.bindLong(3, entity.getPageIndex());
        statement.bindLong(4, entity.getKind());
        statement.bindLong(5, entity.getShape());
        statement.bindDouble(6, entity.getLeft());
        statement.bindDouble(7, entity.getTop());
        statement.bindDouble(8, entity.getRight());
        statement.bindDouble(9, entity.getBottom());
        statement.bindLong(10, entity.getColorArgb());
        statement.bindString(11, entity.getNote());
        statement.bindLong(12, entity.getCreatedAt());
      }
    };
    this.__insertionAdapterOfReadingSession = new EntityInsertionAdapter<ReadingSession>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "INSERT OR REPLACE INTO `ReadingSession` (`id`,`bookId`,`bookTitle`,`epochDay`,`durationSeconds`,`targetSeconds`,`completedGoal`,`pagesRead`,`endedAt`) VALUES (nullif(?, 0),?,?,?,?,?,?,?,?)";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final ReadingSession entity) {
        statement.bindLong(1, entity.getId());
        if (entity.getBookId() == null) {
          statement.bindNull(2);
        } else {
          statement.bindLong(2, entity.getBookId());
        }
        statement.bindString(3, entity.getBookTitle());
        statement.bindLong(4, entity.getEpochDay());
        statement.bindLong(5, entity.getDurationSeconds());
        if (entity.getTargetSeconds() == null) {
          statement.bindNull(6);
        } else {
          statement.bindLong(6, entity.getTargetSeconds());
        }
        final int _tmp = entity.getCompletedGoal() ? 1 : 0;
        statement.bindLong(7, _tmp);
        statement.bindLong(8, entity.getPagesRead());
        statement.bindLong(9, entity.getEndedAt());
      }
    };
    this.__updateAdapterOfBookAnnotation = new EntityDeletionOrUpdateAdapter<BookAnnotation>(__db) {
      @Override
      @NonNull
      protected String createQuery() {
        return "UPDATE OR ABORT `BookAnnotation` SET `id` = ?,`bookId` = ?,`pageIndex` = ?,`kind` = ?,`shape` = ?,`left` = ?,`top` = ?,`right` = ?,`bottom` = ?,`colorArgb` = ?,`note` = ?,`createdAt` = ? WHERE `id` = ?";
      }

      @Override
      protected void bind(@NonNull final SupportSQLiteStatement statement,
          @NonNull final BookAnnotation entity) {
        statement.bindLong(1, entity.getId());
        statement.bindLong(2, entity.getBookId());
        statement.bindLong(3, entity.getPageIndex());
        statement.bindLong(4, entity.getKind());
        statement.bindLong(5, entity.getShape());
        statement.bindDouble(6, entity.getLeft());
        statement.bindDouble(7, entity.getTop());
        statement.bindDouble(8, entity.getRight());
        statement.bindDouble(9, entity.getBottom());
        statement.bindLong(10, entity.getColorArgb());
        statement.bindString(11, entity.getNote());
        statement.bindLong(12, entity.getCreatedAt());
        statement.bindLong(13, entity.getId());
      }
    };
    this.__preparedStmtOfUpdateProgress = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE PdfBook SET currentPage = ?, lastReadAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfAddReadSeconds = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE PdfBook SET totalReadSeconds = totalReadSeconds + ?, lastReadAt = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfUpdateBookmarks = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE PdfBook SET bookmarkedPages = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfRenameBook = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "UPDATE PdfBook SET title = ? WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteBook = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM PdfBook WHERE id = ?";
        return _query;
      }
    };
    this.__preparedStmtOfDeleteAnnotation = new SharedSQLiteStatement(__db) {
      @Override
      @NonNull
      public String createQuery() {
        final String _query = "DELETE FROM BookAnnotation WHERE id = ?";
        return _query;
      }
    };
  }

  @Override
  public Object insertBook(final PdfBook book, final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfPdfBook.insertAndReturnId(book);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertAnnotation(final BookAnnotation annotation,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfBookAnnotation.insertAndReturnId(annotation);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object insertSession(final ReadingSession session,
      final Continuation<? super Long> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Long>() {
      @Override
      @NonNull
      public Long call() throws Exception {
        __db.beginTransaction();
        try {
          final Long _result = __insertionAdapterOfReadingSession.insertAndReturnId(session);
          __db.setTransactionSuccessful();
          return _result;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateAnnotation(final BookAnnotation annotation,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        __db.beginTransaction();
        try {
          __updateAdapterOfBookAnnotation.handle(annotation);
          __db.setTransactionSuccessful();
          return Unit.INSTANCE;
        } finally {
          __db.endTransaction();
        }
      }
    }, $completion);
  }

  @Override
  public Object updateProgress(final long id, final int page, final long lastReadAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateProgress.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, page);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, lastReadAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfUpdateProgress.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object addReadSeconds(final long id, final long deltaSeconds, final long lastReadAt,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfAddReadSeconds.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, deltaSeconds);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, lastReadAt);
        _argIndex = 3;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfAddReadSeconds.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object updateBookmarks(final long id, final String bookmarks,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfUpdateBookmarks.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, bookmarks);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfUpdateBookmarks.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object renameBook(final long id, final String title,
      final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfRenameBook.acquire();
        int _argIndex = 1;
        _stmt.bindString(_argIndex, title);
        _argIndex = 2;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfRenameBook.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteBook(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteBook.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfDeleteBook.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Object deleteAnnotation(final long id, final Continuation<? super Unit> $completion) {
    return CoroutinesRoom.execute(__db, true, new Callable<Unit>() {
      @Override
      @NonNull
      public Unit call() throws Exception {
        final SupportSQLiteStatement _stmt = __preparedStmtOfDeleteAnnotation.acquire();
        int _argIndex = 1;
        _stmt.bindLong(_argIndex, id);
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
          __preparedStmtOfDeleteAnnotation.release(_stmt);
        }
      }
    }, $completion);
  }

  @Override
  public Flow<List<PdfBook>> observeBooks() {
    final String _sql = "SELECT * FROM PdfBook ORDER BY lastReadAt DESC, id DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"PdfBook"}, new Callable<List<PdfBook>>() {
      @Override
      @NonNull
      public List<PdfBook> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFileName = CursorUtil.getColumnIndexOrThrow(_cursor, "fileName");
          final int _cursorIndexOfStoragePath = CursorUtil.getColumnIndexOrThrow(_cursor, "storagePath");
          final int _cursorIndexOfCoverPath = CursorUtil.getColumnIndexOrThrow(_cursor, "coverPath");
          final int _cursorIndexOfPageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "pageCount");
          final int _cursorIndexOfCurrentPage = CursorUtil.getColumnIndexOrThrow(_cursor, "currentPage");
          final int _cursorIndexOfFileSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "fileSizeBytes");
          final int _cursorIndexOfAddedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "addedAt");
          final int _cursorIndexOfLastReadAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastReadAt");
          final int _cursorIndexOfTotalReadSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "totalReadSeconds");
          final int _cursorIndexOfBookmarkedPages = CursorUtil.getColumnIndexOrThrow(_cursor, "bookmarkedPages");
          final List<PdfBook> _result = new ArrayList<PdfBook>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final PdfBook _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFileName;
            _tmpFileName = _cursor.getString(_cursorIndexOfFileName);
            final String _tmpStoragePath;
            _tmpStoragePath = _cursor.getString(_cursorIndexOfStoragePath);
            final String _tmpCoverPath;
            if (_cursor.isNull(_cursorIndexOfCoverPath)) {
              _tmpCoverPath = null;
            } else {
              _tmpCoverPath = _cursor.getString(_cursorIndexOfCoverPath);
            }
            final int _tmpPageCount;
            _tmpPageCount = _cursor.getInt(_cursorIndexOfPageCount);
            final int _tmpCurrentPage;
            _tmpCurrentPage = _cursor.getInt(_cursorIndexOfCurrentPage);
            final long _tmpFileSizeBytes;
            _tmpFileSizeBytes = _cursor.getLong(_cursorIndexOfFileSizeBytes);
            final long _tmpAddedAt;
            _tmpAddedAt = _cursor.getLong(_cursorIndexOfAddedAt);
            final long _tmpLastReadAt;
            _tmpLastReadAt = _cursor.getLong(_cursorIndexOfLastReadAt);
            final long _tmpTotalReadSeconds;
            _tmpTotalReadSeconds = _cursor.getLong(_cursorIndexOfTotalReadSeconds);
            final String _tmpBookmarkedPages;
            _tmpBookmarkedPages = _cursor.getString(_cursorIndexOfBookmarkedPages);
            _item = new PdfBook(_tmpId,_tmpTitle,_tmpFileName,_tmpStoragePath,_tmpCoverPath,_tmpPageCount,_tmpCurrentPage,_tmpFileSizeBytes,_tmpAddedAt,_tmpLastReadAt,_tmpTotalReadSeconds,_tmpBookmarkedPages);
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
  public Object getBook(final long id, final Continuation<? super PdfBook> $completion) {
    final String _sql = "SELECT * FROM PdfBook WHERE id = ?";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, id);
    final CancellationSignal _cancellationSignal = DBUtil.createCancellationSignal();
    return CoroutinesRoom.execute(__db, false, _cancellationSignal, new Callable<PdfBook>() {
      @Override
      @Nullable
      public PdfBook call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "title");
          final int _cursorIndexOfFileName = CursorUtil.getColumnIndexOrThrow(_cursor, "fileName");
          final int _cursorIndexOfStoragePath = CursorUtil.getColumnIndexOrThrow(_cursor, "storagePath");
          final int _cursorIndexOfCoverPath = CursorUtil.getColumnIndexOrThrow(_cursor, "coverPath");
          final int _cursorIndexOfPageCount = CursorUtil.getColumnIndexOrThrow(_cursor, "pageCount");
          final int _cursorIndexOfCurrentPage = CursorUtil.getColumnIndexOrThrow(_cursor, "currentPage");
          final int _cursorIndexOfFileSizeBytes = CursorUtil.getColumnIndexOrThrow(_cursor, "fileSizeBytes");
          final int _cursorIndexOfAddedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "addedAt");
          final int _cursorIndexOfLastReadAt = CursorUtil.getColumnIndexOrThrow(_cursor, "lastReadAt");
          final int _cursorIndexOfTotalReadSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "totalReadSeconds");
          final int _cursorIndexOfBookmarkedPages = CursorUtil.getColumnIndexOrThrow(_cursor, "bookmarkedPages");
          final PdfBook _result;
          if (_cursor.moveToFirst()) {
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final String _tmpTitle;
            _tmpTitle = _cursor.getString(_cursorIndexOfTitle);
            final String _tmpFileName;
            _tmpFileName = _cursor.getString(_cursorIndexOfFileName);
            final String _tmpStoragePath;
            _tmpStoragePath = _cursor.getString(_cursorIndexOfStoragePath);
            final String _tmpCoverPath;
            if (_cursor.isNull(_cursorIndexOfCoverPath)) {
              _tmpCoverPath = null;
            } else {
              _tmpCoverPath = _cursor.getString(_cursorIndexOfCoverPath);
            }
            final int _tmpPageCount;
            _tmpPageCount = _cursor.getInt(_cursorIndexOfPageCount);
            final int _tmpCurrentPage;
            _tmpCurrentPage = _cursor.getInt(_cursorIndexOfCurrentPage);
            final long _tmpFileSizeBytes;
            _tmpFileSizeBytes = _cursor.getLong(_cursorIndexOfFileSizeBytes);
            final long _tmpAddedAt;
            _tmpAddedAt = _cursor.getLong(_cursorIndexOfAddedAt);
            final long _tmpLastReadAt;
            _tmpLastReadAt = _cursor.getLong(_cursorIndexOfLastReadAt);
            final long _tmpTotalReadSeconds;
            _tmpTotalReadSeconds = _cursor.getLong(_cursorIndexOfTotalReadSeconds);
            final String _tmpBookmarkedPages;
            _tmpBookmarkedPages = _cursor.getString(_cursorIndexOfBookmarkedPages);
            _result = new PdfBook(_tmpId,_tmpTitle,_tmpFileName,_tmpStoragePath,_tmpCoverPath,_tmpPageCount,_tmpCurrentPage,_tmpFileSizeBytes,_tmpAddedAt,_tmpLastReadAt,_tmpTotalReadSeconds,_tmpBookmarkedPages);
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
  public Flow<List<BookAnnotation>> observeAnnotations(final long bookId) {
    final String _sql = "SELECT * FROM BookAnnotation WHERE bookId = ? ORDER BY pageIndex ASC, top ASC, createdAt ASC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 1);
    int _argIndex = 1;
    _statement.bindLong(_argIndex, bookId);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"BookAnnotation"}, new Callable<List<BookAnnotation>>() {
      @Override
      @NonNull
      public List<BookAnnotation> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBookId = CursorUtil.getColumnIndexOrThrow(_cursor, "bookId");
          final int _cursorIndexOfPageIndex = CursorUtil.getColumnIndexOrThrow(_cursor, "pageIndex");
          final int _cursorIndexOfKind = CursorUtil.getColumnIndexOrThrow(_cursor, "kind");
          final int _cursorIndexOfShape = CursorUtil.getColumnIndexOrThrow(_cursor, "shape");
          final int _cursorIndexOfLeft = CursorUtil.getColumnIndexOrThrow(_cursor, "left");
          final int _cursorIndexOfTop = CursorUtil.getColumnIndexOrThrow(_cursor, "top");
          final int _cursorIndexOfRight = CursorUtil.getColumnIndexOrThrow(_cursor, "right");
          final int _cursorIndexOfBottom = CursorUtil.getColumnIndexOrThrow(_cursor, "bottom");
          final int _cursorIndexOfColorArgb = CursorUtil.getColumnIndexOrThrow(_cursor, "colorArgb");
          final int _cursorIndexOfNote = CursorUtil.getColumnIndexOrThrow(_cursor, "note");
          final int _cursorIndexOfCreatedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "createdAt");
          final List<BookAnnotation> _result = new ArrayList<BookAnnotation>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BookAnnotation _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final long _tmpBookId;
            _tmpBookId = _cursor.getLong(_cursorIndexOfBookId);
            final int _tmpPageIndex;
            _tmpPageIndex = _cursor.getInt(_cursorIndexOfPageIndex);
            final int _tmpKind;
            _tmpKind = _cursor.getInt(_cursorIndexOfKind);
            final int _tmpShape;
            _tmpShape = _cursor.getInt(_cursorIndexOfShape);
            final float _tmpLeft;
            _tmpLeft = _cursor.getFloat(_cursorIndexOfLeft);
            final float _tmpTop;
            _tmpTop = _cursor.getFloat(_cursorIndexOfTop);
            final float _tmpRight;
            _tmpRight = _cursor.getFloat(_cursorIndexOfRight);
            final float _tmpBottom;
            _tmpBottom = _cursor.getFloat(_cursorIndexOfBottom);
            final long _tmpColorArgb;
            _tmpColorArgb = _cursor.getLong(_cursorIndexOfColorArgb);
            final String _tmpNote;
            _tmpNote = _cursor.getString(_cursorIndexOfNote);
            final long _tmpCreatedAt;
            _tmpCreatedAt = _cursor.getLong(_cursorIndexOfCreatedAt);
            _item = new BookAnnotation(_tmpId,_tmpBookId,_tmpPageIndex,_tmpKind,_tmpShape,_tmpLeft,_tmpTop,_tmpRight,_tmpBottom,_tmpColorArgb,_tmpNote,_tmpCreatedAt);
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
  public Flow<List<BookAnnotationCount>> observeAnnotationCounts() {
    final String _sql = "SELECT bookId, COUNT(*) AS count FROM BookAnnotation GROUP BY bookId";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"BookAnnotation"}, new Callable<List<BookAnnotationCount>>() {
      @Override
      @NonNull
      public List<BookAnnotationCount> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfBookId = 0;
          final int _cursorIndexOfCount = 1;
          final List<BookAnnotationCount> _result = new ArrayList<BookAnnotationCount>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final BookAnnotationCount _item;
            final long _tmpBookId;
            _tmpBookId = _cursor.getLong(_cursorIndexOfBookId);
            final int _tmpCount;
            _tmpCount = _cursor.getInt(_cursorIndexOfCount);
            _item = new BookAnnotationCount(_tmpBookId,_tmpCount);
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
  public Flow<List<ReadingSession>> observeSessions() {
    final String _sql = "SELECT * FROM ReadingSession ORDER BY endedAt DESC";
    final RoomSQLiteQuery _statement = RoomSQLiteQuery.acquire(_sql, 0);
    return CoroutinesRoom.createFlow(__db, false, new String[] {"ReadingSession"}, new Callable<List<ReadingSession>>() {
      @Override
      @NonNull
      public List<ReadingSession> call() throws Exception {
        final Cursor _cursor = DBUtil.query(__db, _statement, false, null);
        try {
          final int _cursorIndexOfId = CursorUtil.getColumnIndexOrThrow(_cursor, "id");
          final int _cursorIndexOfBookId = CursorUtil.getColumnIndexOrThrow(_cursor, "bookId");
          final int _cursorIndexOfBookTitle = CursorUtil.getColumnIndexOrThrow(_cursor, "bookTitle");
          final int _cursorIndexOfEpochDay = CursorUtil.getColumnIndexOrThrow(_cursor, "epochDay");
          final int _cursorIndexOfDurationSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "durationSeconds");
          final int _cursorIndexOfTargetSeconds = CursorUtil.getColumnIndexOrThrow(_cursor, "targetSeconds");
          final int _cursorIndexOfCompletedGoal = CursorUtil.getColumnIndexOrThrow(_cursor, "completedGoal");
          final int _cursorIndexOfPagesRead = CursorUtil.getColumnIndexOrThrow(_cursor, "pagesRead");
          final int _cursorIndexOfEndedAt = CursorUtil.getColumnIndexOrThrow(_cursor, "endedAt");
          final List<ReadingSession> _result = new ArrayList<ReadingSession>(_cursor.getCount());
          while (_cursor.moveToNext()) {
            final ReadingSession _item;
            final long _tmpId;
            _tmpId = _cursor.getLong(_cursorIndexOfId);
            final Long _tmpBookId;
            if (_cursor.isNull(_cursorIndexOfBookId)) {
              _tmpBookId = null;
            } else {
              _tmpBookId = _cursor.getLong(_cursorIndexOfBookId);
            }
            final String _tmpBookTitle;
            _tmpBookTitle = _cursor.getString(_cursorIndexOfBookTitle);
            final long _tmpEpochDay;
            _tmpEpochDay = _cursor.getLong(_cursorIndexOfEpochDay);
            final long _tmpDurationSeconds;
            _tmpDurationSeconds = _cursor.getLong(_cursorIndexOfDurationSeconds);
            final Long _tmpTargetSeconds;
            if (_cursor.isNull(_cursorIndexOfTargetSeconds)) {
              _tmpTargetSeconds = null;
            } else {
              _tmpTargetSeconds = _cursor.getLong(_cursorIndexOfTargetSeconds);
            }
            final boolean _tmpCompletedGoal;
            final int _tmp;
            _tmp = _cursor.getInt(_cursorIndexOfCompletedGoal);
            _tmpCompletedGoal = _tmp != 0;
            final int _tmpPagesRead;
            _tmpPagesRead = _cursor.getInt(_cursorIndexOfPagesRead);
            final long _tmpEndedAt;
            _tmpEndedAt = _cursor.getLong(_cursorIndexOfEndedAt);
            _item = new ReadingSession(_tmpId,_tmpBookId,_tmpBookTitle,_tmpEpochDay,_tmpDurationSeconds,_tmpTargetSeconds,_tmpCompletedGoal,_tmpPagesRead,_tmpEndedAt);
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

  @NonNull
  public static List<Class<?>> getRequiredConverters() {
    return Collections.emptyList();
  }
}
