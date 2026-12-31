package com.arcadehub.app.utils

import android.content.Context
import android.net.Uri
import android.provider.DocumentsContract
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class ScannedRomFile(
    val displayName: String,
    val gameTitle: String,
    val uri: Uri,
    val extension: String
)

object RomFolderScanner {

    val SUPPORTED_EXTENSIONS = setOf(
        "iso", "chd", "cso", "bin", "cue",
        "nsp", "xci", "gba", "nds", "3ds",
        "zip", "7z"
    )

    /**
     * Escanea de forma recursiva (hasta 3 niveles de profundidad) una carpeta elegida con SAF
     * (`OpenDocumentTree`) y devuelve los archivos con extensiones de ROM/ISO compatibles.
     */
    suspend fun scanFolder(
        context: Context,
        treeUri: Uri,
        maxDepth: Int = 3,
        maxItems: Int = 200
    ): List<ScannedRomFile> = withContext(Dispatchers.IO) {
        val results = mutableListOf<ScannedRomFile>()
        val visitedDirs = mutableSetOf<String>()

        val rootDocId = runCatching {
            DocumentsContract.getTreeDocumentId(treeUri)
        }.getOrNull() ?: return@withContext emptyList()

        fun walk(parentDocId: String, depth: Int) {
            if (depth > maxDepth || results.size >= maxItems) return
            if (!visitedDirs.add(parentDocId)) return

            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocId)
            val projection = arrayOf(
                DocumentsContract.Document.COLUMN_DOCUMENT_ID,
                DocumentsContract.Document.COLUMN_DISPLAY_NAME,
                DocumentsContract.Document.COLUMN_MIME_TYPE
            )

            runCatching {
                context.contentResolver.query(childrenUri, projection, null, null, null)?.use { cursor ->
                    val idIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                    val nameIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                    val mimeIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_MIME_TYPE)

                    while (cursor.moveToNext() && results.size < maxItems) {
                        val docId = if (idIdx >= 0) cursor.getString(idIdx) else continue
                        val name = if (nameIdx >= 0) cursor.getString(nameIdx).orEmpty() else ""
                        val mime = if (mimeIdx >= 0) cursor.getString(mimeIdx).orEmpty() else ""
                        if (docId.isNullOrBlank() || name.isBlank()) continue

                        if (mime == DocumentsContract.Document.MIME_TYPE_DIR) {
                            walk(docId, depth + 1)
                        } else {
                            val ext = name.substringAfterLast('.', "").lowercase()
                            if (ext in SUPPORTED_EXTENSIONS) {
                                val fileUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                                val title = name.substringBeforeLast('.').ifBlank { name }
                                results.add(
                                    ScannedRomFile(
                                        displayName = name,
                                        gameTitle = title,
                                        uri = fileUri,
                                        extension = ext
                                    )
                                )
                            }
                        }
                    }
                }
            }
        }

        walk(rootDocId, 0)
        results.sortedBy { it.gameTitle.lowercase() }
    }
}
