package app.vaultmed.android.data

import android.content.Context
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume

/**
 * Free, zero-bloat Play Services ML Kit Text Recognition helper.
 * Works fully offline once Play Services fetches the Latin model.
 */
object OnDeviceOcrHelper {
    suspend fun recognizeText(context: Context, uri: Uri): String? {
        val image = runCatching { InputImage.fromFilePath(context, uri) }.getOrNull() ?: return null
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return suspendCancellableCoroutine { cont ->
            recognizer.process(image)
                .addOnSuccessListener { result ->
                    recognizer.close()
                    cont.resume(result.text.trim().take(2400).takeIf { it.isNotBlank() })
                }
                .addOnFailureListener {
                    recognizer.close()
                    cont.resume(null)
                }
        }
    }
}
