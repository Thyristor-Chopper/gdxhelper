package io.potatogun.gdxhelper;

import com.badlogic.gdx.Gdx;

import io.potatogun.gdxhelper.util.Input;
import io.potatogun.gdxhelper.util.getGameInstance;
import io.potatogun.gdxhelper.util.takeIfInstance;

/**
 * 게임 화면(창)의 정보
 */
object Window {
	// 창 크기 캐시
	/**
	 * 현재 창의 너비
	 */
	@get:JvmStatic var width = 0f  // lateinit이 불가하여 0으로 초기화
		private set;
	/**
	 * 현재 창의 높이
	 */
	@get:JvmStatic var height = 0f
		private set;
	/**
	 * 현재 창의 너비 (정수형)
	 */
	@get:JvmStatic var intWidth = 0
		private set;
	/**
	 * 현재 창의 높이 (정수형)
	 */
	@get:JvmStatic var intHeight = 0
		private set;
	@get:JvmSynthetic internal var fixedWidth = 0
		private set;
	@get:JvmSynthetic internal var fixedHeight = 0
		private set;
	@get:JvmStatic var realWidth = 0
		private set;
	@get:JvmStatic var realHeight = 0
		private set;

	init {
		updateWindowSize();
	}

	/**
	 * 창 제목을 변경한다.
	 *
	 * @param title 전체 제목
	 */
	@JvmStatic inline fun setTitle(title: CharSequence) {
		Gdx.graphics.setTitle(if(title is String) title else title.toString());
	}

	fun setFixedSize(width: Int, height: Int) {
		if(width < 0 || height < 0)
			throw IllegalArgumentException("invalid dimensions");

		fixedWidth = width;
		fixedHeight = height;
		updateWindowSize();
		getGameInstance().resize(width, height);
	}

	/**
	 * 창 크기 캐시를 최신화한다.
	 */
	@JvmSynthetic internal fun updateWindowSize() {
		this.realWidth = Gdx.graphics.width;
		this.realHeight = Gdx.graphics.height;
		if(fixedWidth == 0 && fixedHeight == 0) {
			this.intWidth = realWidth;
			this.intHeight = realHeight;
			this.width = realWidth.toFloat();
			this.height = realHeight.toFloat();
			Input.xMultiplier = 1f;
			Input.yMultiplier = 1f;
		} else {
			this.intWidth = fixedWidth;
			this.intHeight = fixedHeight;
			this.width = fixedWidth.toFloat();
			this.height = fixedHeight.toFloat();
			Input.xMultiplier = fixedWidth.toFloat() / realWidth.toFloat();
			Input.yMultiplier = fixedHeight.toFloat() / realHeight.toFloat();
		}
	}
}
