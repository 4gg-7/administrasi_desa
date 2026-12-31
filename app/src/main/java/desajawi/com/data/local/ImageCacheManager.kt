package desajawi.com.data.local

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.util.Base64
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class ImageCacheManager(private val context: Context) {

    private val cacheDir = File(context.filesDir, "laporan_images")

    init {
        if (!cacheDir.exists()) {
            cacheDir.mkdirs()
        }
    }

    suspend fun saveBase64Image(id: String, base64: String): String? = withContext(Dispatchers.IO) {
        try {
            val file = File(cacheDir, "img_$id.webp")
            if (file.exists()) return@withContext file.absolutePath

            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
            
            FileOutputStream(file).use { out ->
                bitmap.compress(Bitmap.CompressFormat.WEBP, 80, out)
            }
            return@withContext file.absolutePath
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getLocalImagePath(id: String): String? {
        val file = File(cacheDir, "img_$id.webp")
        return if (file.exists()) file.absolutePath else null
    }

    fun clearAllCache() {
        if (cacheDir.exists()) {
            cacheDir.deleteRecursively()
            cacheDir.mkdirs()
        }
    }
}
