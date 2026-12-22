package com.soultechnologies.souledge.ui

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.soultechnologies.souledge.core.Room
import com.soultechnologies.souledge.ui.theme.Bad
import com.soultechnologies.souledge.ui.theme.Mint
import com.soultechnologies.souledge.ui.theme.TextHi
import com.soultechnologies.souledge.ui.theme.TextLow
import java.io.File

/**
 * A voice note on a shape, for the workshop.
 *
 * He speaks about that piece - "دي فيها كمرة، خد بالك" - and the note stays with the
 * shape: the man on site plays it where he is standing. Recording is the only thing
 * here that needs a permission, and a refused permission says so in his language
 * instead of doing nothing.
 */
object VoiceNotes {

    private var recorder: MediaRecorder? = null
    private var player: MediaPlayer? = null

    fun dir(context: Context): File = File(context.filesDir, "notes").apply { mkdirs() }

    fun newFile(context: Context): File = File(dir(context), "note-" + System.currentTimeMillis() + ".m4a")

    /** Starts recording. Returns false when the phone will not record. */
    fun start(context: Context): File? {
        stopRecording()
        val file = newFile(context)
        return try {
            val r = if (android.os.Build.VERSION.SDK_INT >= 31) {
                MediaRecorder(context)
            } else {
                @Suppress("DEPRECATION")
                MediaRecorder()
            }
            r.setAudioSource(MediaRecorder.AudioSource.MIC)
            r.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
            r.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
            r.setAudioEncodingBitRate(64000)
            r.setAudioSamplingRate(44100)
            r.setOutputFile(file.absolutePath)
            r.prepare()
            r.start()
            recorder = r
            file
        } catch (e: Exception) {
            stopRecording()
            null
        }
    }

    /** Stops recording. The file is already on disk; nothing else is needed. */
    fun stopRecording() {
        val r = recorder ?: return
        recorder = null
        try {
            r.stop()
        } catch (e: Exception) {
            // Too short a recording throws on stop. Nothing was kept, which is right.
        } finally {
            try {
                r.release()
            } catch (ignored: Exception) {
            }
        }
    }

    /** Stops and hands back the path, or null when the note is empty. */
    fun stopRecordingKeeping(file: File?): String? {
        stopRecording()
        return file?.takeIf { it.exists() && it.length() > 0 }?.absolutePath
    }

    fun play(path: String) {
        stopPlaying()
        player = try {
            MediaPlayer().apply {
                setDataSource(path)
                prepare()
                start()
            }
        } catch (e: Exception) {
            null
        }
    }

    fun stopPlaying() {
        try {
            player?.stop()
            player?.release()
        } catch (e: Exception) {
        }
        player = null
    }

    fun hasPermission(context: Context): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
            PackageManager.PERMISSION_GRANTED
}

/** The note on this shape: record it, play it, or take it off. */
@Composable
fun VoiceNoteRow(room: Room, onChange: (Room) -> Unit) {
    val context = LocalContext.current
    var recording by remember { mutableStateOf(false) }
    var file by remember { mutableStateOf<File?>(null) }
    var denied by remember { mutableStateOf(false) }

    DisposableEffect(Unit) {
        onDispose {
            VoiceNotes.stopPlaying()
            if (recording) VoiceNotes.stopRecording()
        }
    }

    val permission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            file = VoiceNotes.start(context)
            recording = file != null
            denied = !recording
        } else {
            denied = true
        }
    }

    Column {
        Text(
            tr("ملاحظة صوتية", "Voice note"),
            style = MaterialTheme.typography.labelMedium,
            color = com.soultechnologies.souledge.ui.theme.TextMid
        )
        Spacer(Modifier.height(6.dp))
        Row(
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (room.noteAudio != null) {
                Pill(text = tr("شغّلها", "Play it"), selected = false) {
                    VoiceNotes.play(room.noteAudio)
                }
                Pill(text = tr("امسحها", "Remove it"), selected = false) {
                    onChange(room.copy(noteAudio = null))
                }
            } else if (recording) {
                Pill(text = tr("وقّف واحفظ", "Stop and keep"), selected = true) {
                    val path = VoiceNotes.stopRecordingKeeping(file)
                    recording = false
                    file = null
                    if (path != null) onChange(room.copy(noteAudio = path))
                }
            } else {
                Pill(text = tr("سجّل", "Record"), selected = false) {
                    if (VoiceNotes.hasPermission(context)) {
                        file = VoiceNotes.start(context)
                        recording = file != null
                        denied = !recording
                    } else {
                        permission.launch(Manifest.permission.RECORD_AUDIO)
                    }
                }
            }
            Text(
                when {
                    denied -> tr("الموبايل رافض التسجيل. اسمح للميكروفون من الإعدادات.", "The phone refused the microphone. Allow it in settings.")
                    recording -> tr("بيسجّل دلوقتي…", "Recording now…")
                    room.noteAudio != null -> tr("محفوظة مع الشكل", "Saved with the shape")
                    else -> tr("قول للورشة أي حاجة عن الشكل ده.", "Say anything about this piece for the workshop.")
                },
                style = MaterialTheme.typography.labelSmall,
                color = if (denied) Bad else TextLow
            )
        }
    }
}
