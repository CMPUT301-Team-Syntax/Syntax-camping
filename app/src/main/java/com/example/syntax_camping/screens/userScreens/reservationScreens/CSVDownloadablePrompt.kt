package com.example.syntax_camping.ui.components // Adjust to match your package

import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext
//This composable function handles the prompt that appears to download a CSV file and was written by LUke
@Composable
fun PromptCsvDownload(
    csvContent: String?,
    defaultFileName: String,
    onDismiss: () -> Unit
) {
    // Only compose the launcher and dialog when there is actual CSV content to download
    if (csvContent == null) return

    val context = LocalContext.current

    val createCsvLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("text/csv")
    ) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { outputStream ->
                    outputStream.write(csvContent.toByteArray())
                }
                Toast.makeText(context, "CSV saved!", Toast.LENGTH_SHORT).show()
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save CSV", Toast.LENGTH_SHORT).show()
            }
        }
        // Reset the state so the dialog closes after saving or cancelling the file picker
        onDismiss()
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Download Reservation CSV") },
        text = { Text("Would you like to save a CSV copy of your reservation details?") },
        confirmButton = {
            TextButton(
                onClick = { createCsvLauncher.launch(defaultFileName) }
            ) {
                Text("Download")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("No Thanks")
            }
        }
    )
}
