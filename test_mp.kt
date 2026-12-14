import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer

fun test(context: Context, resId: Int, audioAttributes: AudioAttributes) {
    val player = MediaPlayer.create(context, resId, audioAttributes, 0)
}
