package com.example.habitflow.reader

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.LruCache
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.roundToInt
import kotlin.math.sqrt

private const val BOOKS_DIR_NAME = "books"
private const val COVER_MAX_WIDTH_PX = 360
private const val COVER_CACHE_MAX_KB = 8 * 1024
private const val MIN_RENDER_WIDTH_PX = 320
private const val MAX_RENDER_WIDTH_PX = 2200
private const val MAX_RENDER_DIMENSION_PX = 4096
private const val MAX_RENDER_PIXELS = 4_500_000L
private val PDF_MAGIC = "%PDF-".toByteArray(Charsets.US_ASCII)

data class ImportedPdfMeta(
    val title: String,
    val fileName: String,
    val storagePath: String,
    val coverPath: String?,
    val pageCount: Int,
    val fileSizeBytes: Long
)

object PdfStorage {
    private val coverCache: LruCache<String, Bitmap> = object : LruCache<String, Bitmap>(COVER_CACHE_MAX_KB) {
        override fun sizeOf(key: String, value: Bitmap): Int =
            (value.allocationByteCount / 1024).coerceAtLeast(1)
    }

    private fun booksDir(context: Context): File {
        val dir = File(context.filesDir, BOOKS_DIR_NAME)
        if (!dir.exists()) dir.mkdirs()
        return dir
    }

    fun resolveBookFile(context: Context, relativePath: String): File? {
        if (relativePath.isBlank()) return null
        return try {
            val root = File(context.filesDir, BOOKS_DIR_NAME).canonicalFile
            val candidate = File(context.filesDir, relativePath).canonicalFile
            val prefix = if (root.path.endsWith(File.separator)) root.path else root.path + File.separator
            if (candidate.path.startsWith(prefix)) candidate else null
        } catch (_: IOException) {
            null
        }
    }

    fun peekCoverBitmap(coverPath: String?): Bitmap? {
        if (coverPath.isNullOrBlank()) return null
        return coverCache.get(coverPath)
    }

    suspend fun loadCoverBitmap(context: Context, coverPath: String?): Bitmap? {
        if (coverPath.isNullOrBlank()) return null
        coverCache.get(coverPath)?.let { return it }
        return withContext(Dispatchers.IO) {
            coroutineContext.ensureActive()
            coverCache.get(coverPath)?.let { return@withContext it }
            try {
                val file = resolveBookFile(context, coverPath) ?: return@withContext null
                if (!file.exists()) return@withContext null
                val decoded = BitmapFactory.decodeFile(file.path) ?: return@withContext null
                coverCache.put(coverPath, decoded)
                decoded
            } catch (e: CancellationException) {
                throw e
            } catch (_: Throwable) {
                null
            }
        }
    }

    fun deleteBookFiles(context: Context, storagePath: String, coverPath: String?) {
        resolveBookFile(context, storagePath)?.let { file ->
            if (file.exists()) file.delete()
        }
        if (!coverPath.isNullOrBlank()) {
            coverCache.remove(coverPath)
            resolveBookFile(context, coverPath)?.let { cover ->
                if (cover.exists()) cover.delete()
            }
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri): ImportedPdfMeta = withContext(Dispatchers.IO) {
        val resolver = context.contentResolver
        val rawDisplayName = queryDisplayName(resolver, uri) ?: "book.pdf"
        val cleanTitle = deriveBookTitle(rawDisplayName)
        val idToken = UUID.randomUUID().toString()
        val dir = booksDir(context)
        val pdfFile = File(dir, "$idToken.pdf")
        val coverFile = File(dir, "${idToken}_cover.jpg")

        var copiedBytes = 0L
        var headerVerified = false
        try {
            val input = resolver.openInputStream(uri)
                ?: throw IOException("Couldn't open the selected PDF file.")
            input.use { stream ->
                FileOutputStream(pdfFile).use { out ->
                    val buffer = ByteArray(16 * 1024)
                    val headerWindow = ByteArray(1024)
                    var headerFilled = 0
                    while (true) {
                        coroutineContext.ensureActive()
                        val read = stream.read(buffer)
                        if (read < 0) break
                        if (read == 0) continue
                        if (headerFilled < headerWindow.size) {
                            val take = minOf(read, headerWindow.size - headerFilled)
                            System.arraycopy(buffer, 0, headerWindow, headerFilled, take)
                            headerFilled += take
                        }
                        out.write(buffer, 0, read)
                        copiedBytes += read
                    }
                    out.flush()
                    headerVerified = containsMagic(headerWindow, headerFilled, PDF_MAGIC)
                }
            }

            if (copiedBytes <= 0L || !headerVerified) {
                throw IllegalArgumentException("Selected file doesn't appear to be a valid PDF.")
            }

            coroutineContext.ensureActive()
            var pageCount = 0
            var savedCover = false
            val pfd = ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY)
            pfd.use { descriptor ->
                val renderer = try {
                    PdfRenderer(descriptor)
                } catch (_: SecurityException) {
                    throw IllegalArgumentException("Password-protected PDFs aren't supported yet.")
                }
                renderer.use { pdf ->
                    pageCount = pdf.pageCount
                    if (pageCount <= 0) {
                        throw IllegalArgumentException("This PDF has no readable pages.")
                    }
                    savedCover = renderCoverThumbnail(pdf, coverFile)
                }
            }

            ImportedPdfMeta(
                title = cleanTitle,
                fileName = rawDisplayName,
                storagePath = "$BOOKS_DIR_NAME/${pdfFile.name}",
                coverPath = if (savedCover) "$BOOKS_DIR_NAME/${coverFile.name}" else null,
                pageCount = pageCount,
                fileSizeBytes = copiedBytes
            )
        } catch (t: Throwable) {
            if (pdfFile.exists()) pdfFile.delete()
            if (coverFile.exists()) coverFile.delete()
            throw t
        }
    }

    private fun renderCoverThumbnail(renderer: PdfRenderer, target: File): Boolean {
        return try {
            renderer.openPage(0).use { page ->
                val pw = page.width.coerceAtLeast(1)
                val ph = page.height.coerceAtLeast(1)
                val scale = COVER_MAX_WIDTH_PX.toFloat() / pw.toFloat()
                val w = (pw * scale).roundToInt().coerceIn(120, COVER_MAX_WIDTH_PX)
                val h = (ph * scale).roundToInt().coerceIn(120, COVER_MAX_WIDTH_PX * 2)
                val bitmap = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
                try {
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    FileOutputStream(target).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                } finally {
                    bitmap.recycle()
                }
            }
            true
        } catch (_: Throwable) {
            if (target.exists()) target.delete()
            false
        }
    }

    private fun queryDisplayName(resolver: android.content.ContentResolver, uri: Uri): String? {
        return try {
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) cursor.getString(idx) else null
                } else {
                    null
                }
            }
        } catch (_: Throwable) {
            null
        } ?: uri.lastPathSegment
    }

    private fun containsMagic(data: ByteArray, length: Int, magic: ByteArray): Boolean {
        if (length < magic.size) return false
        val lastStart = length - magic.size
        for (i in 0..lastStart) {
            var matched = true
            for (j in magic.indices) {
                if (data[i + j] != magic[j]) {
                    matched = false
                    break
                }
            }
            if (matched) return true
        }
        return false
    }
}

private data class PageCacheKey(val pageIndex: Int, val bucketWidthPx: Int)

/**
 * Thread-safe wrapper around Android's [PdfRenderer] with memory-bounded bitmap caching.
 * Bitmaps are intentionally not recycled on LRU eviction so active Compose frames never draw a recycled bitmap.
 */
class PdfDocumentSession private constructor(
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val pageCount: Int
) : AutoCloseable {
    private val renderLock = Any()
    @Volatile
    private var closed = false
    private val pageAspectRatios = ConcurrentHashMap<Int, Float>()

    fun peekPageAspectRatio(pageIndex: Int): Float? = pageAspectRatios[pageIndex]

    suspend fun getPageAspectRatio(pageIndex: Int, fallback: Float = 0.707f): Float = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        pageAspectRatios[pageIndex]?.let { return@withContext it }
        if (closed || pageIndex !in 0 until pageCount) return@withContext fallback
        synchronized(renderLock) {
            coroutineContext.ensureActive()
            pageAspectRatios[pageIndex]?.let { return@synchronized it }
            if (closed || pageIndex !in 0 until pageCount) return@synchronized fallback
            try {
                renderer.openPage(pageIndex).use { page ->
                    val ratio = (page.width.coerceAtLeast(1).toFloat() / page.height.coerceAtLeast(1).toFloat())
                        .coerceIn(0.35f, 3.0f)
                    pageAspectRatios[pageIndex] = ratio
                    ratio
                }
            } catch (_: Throwable) {
                fallback
            }
        }
    }

    private val cache: LruCache<PageCacheKey, Bitmap> = run {
        val maxKb = (Runtime.getRuntime().maxMemory() / 1024L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
        val budgetKb = (maxKb / 7).coerceIn(12 * 1024, 48 * 1024)
        object : LruCache<PageCacheKey, Bitmap>(budgetKb) {
            override fun sizeOf(key: PageCacheKey, value: Bitmap): Int =
                (value.allocationByteCount / 1024).coerceAtLeast(1)
        }
    }

    fun peekBestCachedPage(pageIndex: Int, desiredWidthPx: Int): Bitmap? {
        if (closed) return null
        val bucket = quantizeWidth(desiredWidthPx)
        cache.get(PageCacheKey(pageIndex, bucket))?.let { return it }
        val snapshot = cache.snapshot()
        return snapshot.entries
            .asSequence()
            .filter { it.key.pageIndex == pageIndex }
            .maxByOrNull { it.key.bucketWidthPx }
            ?.value
    }

    suspend fun renderPage(pageIndex: Int, targetWidthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        coroutineContext.ensureActive()
        if (closed || pageIndex !in 0 until pageCount) return@withContext null
        val bucket = quantizeWidth(targetWidthPx)
        val key = PageCacheKey(pageIndex, bucket)
        cache.get(key)?.let { return@withContext it }

        synchronized(renderLock) {
            coroutineContext.ensureActive()
            if (closed || pageIndex !in 0 until pageCount) return@withContext null
            cache.get(key)?.let { return@withContext it }
            renderPageLocked(pageIndex, bucket, key)
        }
    }

    private fun renderPageLocked(pageIndex: Int, bucket: Int, key: PageCacheKey): Bitmap? {
        for (attempt in 0..1) {
            var createdBitmap: Bitmap? = null
            try {
                return renderer.openPage(pageIndex).use { page ->
                    val pw = page.width.coerceAtLeast(1)
                    val ph = page.height.coerceAtLeast(1)
                    pageAspectRatios[pageIndex] = (pw.toFloat() / ph.toFloat()).coerceIn(0.35f, 3.0f)
                    var targetW = bucket.toDouble()
                    var targetH = targetW * ph.toDouble() / pw.toDouble()
                    val maxDim = maxOf(targetW, targetH)
                    if (maxDim > MAX_RENDER_DIMENSION_PX) {
                        val dimScale = MAX_RENDER_DIMENSION_PX.toDouble() / maxDim
                        targetW *= dimScale
                        targetH *= dimScale
                    }
                    val totalPixels = targetW * targetH
                    if (totalPixels > MAX_RENDER_PIXELS.toDouble()) {
                        val factor = sqrt(MAX_RENDER_PIXELS.toDouble() / totalPixels)
                        targetW *= factor
                        targetH *= factor
                    }
                    if (attempt == 1) {
                        targetW *= 0.7
                        targetH *= 0.7
                    }
                    val bmpW = targetW.roundToInt().coerceIn(1, MAX_RENDER_DIMENSION_PX)
                    val bmpH = targetH.roundToInt().coerceIn(1, MAX_RENDER_DIMENSION_PX)

                    val bitmap = Bitmap.createBitmap(bmpW, bmpH, Bitmap.Config.ARGB_8888)
                    createdBitmap = bitmap
                    bitmap.eraseColor(Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    cache.put(key, bitmap)
                    createdBitmap = null
                    bitmap
                }
            } catch (_: OutOfMemoryError) {
                createdBitmap?.recycle()
                cache.evictAll()
                if (attempt == 1) return null
            } catch (_: Throwable) {
                createdBitmap?.recycle()
                return null
            }
        }
        return null
    }

    override fun close() {
        synchronized(renderLock) {
            if (closed) return
            closed = true
            cache.evictAll()
            pageAspectRatios.clear()
            try {
                renderer.close()
            } catch (_: Throwable) {
            }
            try {
                descriptor.close()
            } catch (_: Throwable) {
            }
        }
    }

    private fun quantizeWidth(widthPx: Int): Int {
        val clamped = widthPx.coerceIn(MIN_RENDER_WIDTH_PX, MAX_RENDER_WIDTH_PX)
        return ((clamped + 63) / 128) * 128
    }

    companion object {
        fun openBlocking(file: File): PdfDocumentSession {
            if (!file.exists() || !file.isFile) {
                throw IOException("Book file could not be found on this device.")
            }
            val pfd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
            val renderer = try {
                PdfRenderer(pfd)
            } catch (t: Throwable) {
                try {
                    pfd.close()
                } catch (_: Throwable) {
                }
                if (t is SecurityException) {
                    throw IllegalArgumentException("Password-protected PDFs aren't supported.")
                }
                throw t
            }
            val pages = renderer.pageCount
            if (pages <= 0) {
                try {
                    renderer.close()
                } catch (_: Throwable) {
                }
                try {
                    pfd.close()
                } catch (_: Throwable) {
                }
                throw IllegalArgumentException("This PDF has no readable pages.")
            }
            return PdfDocumentSession(pfd, renderer, pages)
        }

        suspend fun open(file: File): PdfDocumentSession = withContext(Dispatchers.IO) {
            coroutineContext.ensureActive()
            openBlocking(file)
        }
    }
}
