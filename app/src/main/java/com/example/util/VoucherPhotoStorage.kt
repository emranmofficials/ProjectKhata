package com.example.util

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BrokenImage
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.UUID

/**
 * Persists selected Android Photo Picker images into app-private storage (`filesDir/vouchers/`)
 * so voucher photos remain viewable across app restarts without requiring any storage permissions.
 * Also provides crash-safe phone/SMS intent helpers.
 */
object VoucherPhotoStorage {

    private const val VOUCHER_DIR_NAME = "vouchers"
    private const val MAX_IMAGE_DIMENSION = 1280

    fun persistVoucherPhoto(context: Context, sourceUri: Uri): String {
        return runCatching {
            val vouchersDir = File(context.filesDir, VOUCHER_DIR_NAME).apply { mkdirs() }
            val fileName = "voucher_${UUID.randomUUID().toString().take(12)}.jpg"
            val targetFile = File(vouchersDir, fileName)

            // Ensure strict path confinement inside app-private vouchers directory
            val baseCanonical = vouchersDir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(baseCanonical)) {
                return sourceUri.toString()
            }

            // First decode bounds only to calculate safe sample size
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxDim > MAX_IMAGE_DIMENSION) {
                while (maxDim / sampleSize > MAX_IMAGE_DIMENSION) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            }

            if (bitmap != null) {
                try {
                    FileOutputStream(targetFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, 82, out)
                    }
                    targetFile.absolutePath
                } finally {
                    bitmap.recycle()
                }
            } else {
                sourceUri.toString()
            }
        }.getOrElse { sourceUri.toString() }
    }

    fun loadVoucherBitmap(context: Context, pathOrUri: String): Bitmap? {
        if (pathOrUri.isBlank()) return null
        return runCatching {
            val opts = BitmapFactory.Options().apply { inSampleSize = 1 }
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input, null, opts)
                }
            } else {
                val vouchersDir = File(context.filesDir, VOUCHER_DIR_NAME)
                val file = File(pathOrUri)
                val baseCanonical = vouchersDir.canonicalPath + File.separator
                if (file.exists() && file.canonicalPath.startsWith(baseCanonical)) {
                    BitmapFactory.decodeFile(file.absolutePath, opts)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private const val PROFILE_DIR_NAME = "worker_photos"
    private const val ORG_DIR_NAME = "org_branding"
    private const val MAX_PROFILE_DIMENSION = 512

    fun persistProfilePhoto(context: Context, sourceUri: Uri): String =
        persistScopedImage(context, sourceUri, PROFILE_DIR_NAME, "profile", MAX_PROFILE_DIMENSION, 85)

    fun persistOrganizationLogo(context: Context, sourceUri: Uri): String =
        persistScopedImage(context, sourceUri, ORG_DIR_NAME, "org_logo", MAX_PROFILE_DIMENSION, 90)

    fun persistContractorPhoto(context: Context, sourceUri: Uri): String =
        persistScopedImage(context, sourceUri, ORG_DIR_NAME, "contractor", MAX_PROFILE_DIMENSION, 85)

    private fun persistScopedImage(
        context: Context,
        sourceUri: Uri,
        dirName: String,
        filePrefix: String,
        maxDimension: Int,
        jpegQuality: Int
    ): String {
        return runCatching {
            val dir = File(context.filesDir, dirName).apply { mkdirs() }
            val fileName = "${filePrefix}_${UUID.randomUUID().toString().take(12)}.jpg"
            val targetFile = File(dir, fileName)
            val baseCanonical = dir.canonicalPath + File.separator
            if (!targetFile.canonicalPath.startsWith(baseCanonical)) {
                return sourceUri.toString()
            }

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, bounds)
            }
            var sampleSize = 1
            val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
            if (maxDim > maxDimension) {
                while (maxDim / sampleSize > maxDimension) {
                    sampleSize *= 2
                }
            }

            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            val bitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
                BitmapFactory.decodeStream(input, null, decodeOpts)
            }

            if (bitmap != null) {
                try {
                    FileOutputStream(targetFile).use { out ->
                        bitmap.compress(Bitmap.CompressFormat.JPEG, jpegQuality, out)
                    }
                    targetFile.absolutePath
                } finally {
                    bitmap.recycle()
                }
            } else {
                sourceUri.toString()
            }
        }.getOrElse { sourceUri.toString() }
    }

    fun loadProfileBitmap(context: Context, pathOrUri: String?): Bitmap? {
        if (pathOrUri.isNullOrBlank()) return null
        return runCatching {
            if (pathOrUri.startsWith("content://") || pathOrUri.startsWith("file://")) {
                val uri = Uri.parse(pathOrUri)
                context.contentResolver.openInputStream(uri)?.use { input ->
                    BitmapFactory.decodeStream(input)
                }
            } else {
                val file = File(pathOrUri)
                if (!file.exists()) return@runCatching null
                val canonical = file.canonicalPath
                val allowedDirs = listOf(PROFILE_DIR_NAME, ORG_DIR_NAME).map {
                    File(context.filesDir, it).canonicalPath + File.separator
                }
                if (allowedDirs.any { canonical.startsWith(it) }) {
                    BitmapFactory.decodeFile(file.absolutePath)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    fun safeDialPhone(context: Context, rawPhone: String): Boolean {
        val sanitized = rawPhone.filter { it.isDigit() || it == '+' }
        if (sanitized.isBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_DIAL, Uri.parse("tel:$sanitized")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    fun safeSendSms(context: Context, rawPhone: String): Boolean {
        val sanitized = rawPhone.filter { it.isDigit() || it == '+' }
        if (sanitized.isBlank()) return false
        return runCatching {
            val intent = Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:$sanitized")).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(intent)
            true
        }.getOrElse {
            runCatching {
                val fallback = Intent(Intent.ACTION_VIEW, Uri.parse("sms:$sanitized")).apply {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                context.startActivity(fallback)
                true
            }.getOrDefault(false)
        }
    }
}

/**
 * Reusable circular profile avatar displaying an uploaded worker/supervisor photo
 * or falling back cleanly to the first character of the person's name.
 */
@Composable
fun WorkerProfileAvatar(
    name: String,
    photoPathOrUri: String?,
    size: androidx.compose.ui.unit.Dp,
    backgroundColor: androidx.compose.ui.graphics.Color,
    contentColor: androidx.compose.ui.graphics.Color,
    modifier: Modifier = Modifier,
    fallbackTextSize: androidx.compose.ui.unit.TextUnit = androidx.compose.ui.unit.TextUnit.Unspecified
) {
    val context = LocalContext.current
    var bitmap by remember(photoPathOrUri) { mutableStateOf<Bitmap?>(null) }

    LaunchedEffect(photoPathOrUri) {
        bitmap = if (photoPathOrUri.isNullOrBlank()) {
            null
        } else {
            withContext(Dispatchers.IO) {
                VoucherPhotoStorage.loadProfileBitmap(context, photoPathOrUri)
            }
        }
    }

    Box(
        modifier = modifier
            .size(size)
            .clip(androidx.compose.foundation.shape.CircleShape)
            .background(backgroundColor),
        contentAlignment = Alignment.Center
    ) {
        val loaded = bitmap
        if (loaded != null) {
            Image(
                bitmap = loaded.asImageBitmap(),
                contentDescription = name.ifBlank { "Profile Photo" },
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
        } else {
            val initial = name.trim().firstOrNull()?.toString() ?: "শ্র"
            Text(
                text = initial,
                color = contentColor,
                fontWeight = FontWeight.ExtraBold,
                fontSize = fallbackTextSize
            )
        }
    }
}

/**
 * Full-screen Material 3 dialog for viewing attached material/expense voucher photos.
 */
@Composable
fun VoucherPhotoViewerDialog(
    photoPathOrUri: String,
    title: String,
    useEnglish: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var bitmap by remember(photoPathOrUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(photoPathOrUri) { mutableStateOf(true) }

    LaunchedEffect(photoPathOrUri) {
        isLoading = true
        bitmap = withContext(Dispatchers.IO) {
            VoucherPhotoStorage.loadVoucherBitmap(context, photoPathOrUri)
        }
        isLoading = false
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.92f)
                .wrapContentHeight()
                .testTag("voucher_photo_viewer_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surface,
            tonalElevation = 6.dp
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.ReceiptLong,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = title.ifBlank { if (useEnglish) "Voucher Photo" else "ভাউচার / রসিদের ছবি" },
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = if (useEnglish) "Close" else "বন্ধ করুন"
                        )
                    }
                }
                HorizontalDivider()

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 240.dp, max = 460.dp)
                        .padding(16.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isLoading -> CircularProgressIndicator()
                        bitmap != null -> Image(
                            bitmap = bitmap!!.asImageBitmap(),
                            contentDescription = if (useEnglish) "Attached Voucher Image" else "সংযুক্ত ভাউচার ছবি",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize()
                        )
                        else -> Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.padding(24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.BrokenImage,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(40.dp)
                            )
                            Text(
                                text = if (useEnglish) {
                                    "Voucher image could not be loaded."
                                } else {
                                    "ভাউচারের ছবিটি লোড করা যায়নি।"
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Button(
                        onClick = onDismiss,
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Text(if (useEnglish) "Close" else "বন্ধ করুন")
                    }
                }
            }
        }
    }
}
