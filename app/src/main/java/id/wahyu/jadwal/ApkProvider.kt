package id.wahyu.jadwal

import android.content.ContentProvider
import android.content.ContentValues
import android.database.Cursor
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.io.FileNotFoundException

// Penyedia URI konten khusus file cache/update.apk tanpa ketergantungan AndroidX FileProvider
class ApkProvider : ContentProvider() {
    companion object {
        const val AUTHORITY = "id.wahyu.jadwal.apkprovider"
        val UPDATE_URI: Uri = Uri.parse("content://$AUTHORITY/update.apk")
    }

    override fun onCreate() = true

    override fun openFile(uri: Uri, mode: String): ParcelFileDescriptor {
        val ctx = context ?: throw FileNotFoundException("Context null")
        val f = File(ctx.cacheDir, "update.apk")
        if (!f.exists()) throw FileNotFoundException("update.apk tidak ditemukan")
        return ParcelFileDescriptor.open(f, ParcelFileDescriptor.MODE_READ_ONLY)
    }

    override fun getType(uri: Uri) = "application/vnd.android.package-archive"
    override fun query(u: Uri, p: Array<out String>?, s: String?, a: Array<out String>?, o: String?): Cursor? = null
    override fun insert(u: Uri, v: ContentValues?): Uri? = null
    override fun delete(u: Uri, s: String?, a: Array<out String>?) = 0
    override fun update(u: Uri, v: ContentValues?, s: String?, a: Array<out String>?) = 0
}
