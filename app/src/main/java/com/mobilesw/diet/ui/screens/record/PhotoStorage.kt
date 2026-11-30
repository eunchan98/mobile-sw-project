package com.mobilesw.diet.ui.screens.record

import android.content.Context
import android.net.Uri
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

/**
 * 식사 사진을 앱 내부 폴더(`files/photos`)에 보관한다.
 * 갤러리 사진도 복사해 두어, 원본이 지워지거나 권한이 사라져도 기록의 사진이 유지된다.
 */
object PhotoStorage {
    private fun dir(context: Context) = File(context.filesDir, "photos").apply { mkdirs() }

    /** 카메라가 사진을 쓸 새 파일. */
    fun newFile(context: Context): File = File(dir(context), "meal_${System.currentTimeMillis()}.jpg")

    /** 카메라 앱에 넘길 content:// 주소. */
    fun cameraUri(context: Context, file: File): Uri =
        FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

    /** DB에 저장할 사진 주소 (file://). */
    fun storedUri(file: File): String = Uri.fromFile(file).toString()

    /** 갤러리에서 고른 사진을 앱 폴더로 복사. 실패하면 null. */
    suspend fun copyFromGallery(context: Context, source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val file = newFile(context)
            context.contentResolver.openInputStream(source)!!.use { input ->
                file.outputStream().use { input.copyTo(it) }
            }
            storedUri(file)
        }.getOrNull()
    }

    /** 앱 폴더의 사진이면 지운다 (사진 교체·삭제·기록 취소 시). */
    fun delete(context: Context, uri: String?) {
        val path = uri?.let { Uri.parse(it) }?.takeIf { it.scheme == "file" }?.path ?: return
        val file = File(path)
        if (file.parentFile == dir(context)) file.delete()
    }
}
