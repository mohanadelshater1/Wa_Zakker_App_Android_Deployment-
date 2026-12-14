import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.net.Uri

fun test(context: Context, resId: Int, uri: Uri, audioAttributes: AudioAttributes) {
    val player1 = MediaPlayer.create(context, resId, audioAttributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
    val player2 = MediaPlayer.create(context, uri, null, audioAttributes, AudioManager.AUDIO_SESSION_ID_GENERATE)
}
