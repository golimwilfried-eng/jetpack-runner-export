package com.example.jetpackrunner

import android.content.Context
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import java.io.File

/**
 * Stockage local de l'image PNG choisie par l'utilisateur (« mon PNG »).
 * Le fichier est copié dans le dossier privé de l'application : il survit aux mises à jour,
 * pas à une désinstallation.
 */
internal object AvatarStore {
    private const val FILE_NAME = "avatar.png"

    fun file(context: Context): File = File(context.filesDir, FILE_NAME)

    fun hasAvatar(context: Context): Boolean =
        runCatching { file(context).let { it.exists() && it.length() > 0 } }.getOrDefault(false)

    fun load(context: Context): ImageBitmap? = runCatching {
        val f = file(context)
        if (f.exists() && f.length() > 0) {
            BitmapFactory.decodeFile(f.absolutePath)?.asImageBitmap()
        } else {
            null
        }
    }.getOrNull()

    /** Copie l'image désignée par [uri] vers le fichier privé. Renvoie true si la copie a réussi. */
    fun save(context: Context, uri: Uri): Boolean = runCatching {
        val input = context.contentResolver.openInputStream(uri) ?: return@runCatching false
        input.use { ins ->
            file(context).outputStream().use { outs -> ins.copyTo(outs) }
        }
        file(context).length() > 0
    }.getOrDefault(false)

    fun clear(context: Context) {
        runCatching { file(context).delete() }
    }
}
