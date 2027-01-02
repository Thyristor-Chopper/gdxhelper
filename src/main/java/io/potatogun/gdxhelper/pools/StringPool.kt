package io.potatogun.gdxhelper.pools;

import com.badlogic.gdx.utils.CharArray;
import com.badlogic.gdx.utils.Pool;

/**
 * 문자열 풀
 */
class StringPool(private val capacity: Int) : Pool<CharArray>() {
	override fun newObject(): CharArray = CharArray(capacity);

	/**
	 * 지정한 문자열의 문자열을 가져온다.
	 */
	inline fun obtain(value: CharSequence): CharArray = obtain().apply { append(value) };

	override fun reset(string: CharArray) {
		string.clear();
	}
}
