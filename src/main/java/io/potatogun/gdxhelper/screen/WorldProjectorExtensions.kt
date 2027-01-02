@file:JvmName("WorldProjectorUtils")
package io.potatogun.gdxhelper.screen;

import com.badlogic.gdx.graphics.Color;

inline fun WorldProjector.drawSubtitles(message: CharSequence) {
	(this as? SubtitlesDrawable)?.drawSubtitles(message);
}

inline fun WorldProjector.drawSubtitles(message: CharSequence, duration: Float) {
	(this as? SubtitlesDrawable)?.drawSubtitles(message, duration);
}

inline fun WorldProjector.drawSubtitles(message: CharSequence, color: Color) {
	(this as? SubtitlesDrawable)?.drawSubtitles(message, color);
}

inline fun WorldProjector.drawSubtitles(message: CharSequence, duration: Float, color: Color) {
	(this as? SubtitlesDrawable)?.drawSubtitles(message, duration, color);
}
