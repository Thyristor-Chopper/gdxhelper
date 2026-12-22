package io.potatogun.gdxhelper.widget;

import com.badlogic.gdx.audio.Sound;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.NinePatch;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Disposable;

import io.potatogun.gdxhelper.util.Input;
import io.potatogun.gdxhelper.util.InputListener;
import io.potatogun.gdxhelper.util.JavaOnly;
import io.potatogun.gdxhelper.util.drawText;
import io.potatogun.gdxhelper.Window;

/**
 * 단추 - 코틀린용 생성자이며 자바 개발자라면 빌더를 사용하면 된다.
 *
 * x과 y 위치는 screenWidth 등이 포함될 경우 창 크기가 바뀔 때마다 값이 달라지므로 람다로 받는다.
 *
 * @constructor 동적 위치를 사용하는 생성자
 * @param    x       X 좌표 계산 함수
 * @param    y       Y 좌표 계산 함수
 * @param    width   단추 너비 계산 함수
 * @param    height  단추 높이 계산 함수
 * @param    caption 단추 라벨 - 영문자 앞에 '&'를 붙이면 단축키가 되며 Windows와 다르게 Alt를 안 눌러도 작동한다. 영문자 이외에는 지원하지 않는다.
 * @property skin    단추의 스킨(텍스처 묶음)
 * @property tint    단추의 오버레이 색(흰색: 변경없음)
 * @property onClick 단추를 눌렀을 때 실행할 서브루틴
 */
class Button(x: Widget.DimensionSupplier, y: Widget.DimensionSupplier, width: Widget.DimensionSupplier, height: Widget.DimensionSupplier = { 25f }, caption: String, private val skin: Skin, private val tint: Color = Color.WHITE, private val onClick: Runnable = {}) : Widget(x, y, width, height), InputListener {
	private val font = skin.font;
	private val accessKey: Char?;
	private val caption: String;
	private var isEnabled = true;
	private var isHover = false;
	private var isPressed = false;
	private var currentPointer = -1;

	/**
	 * 단추 - 코틀린용 생성자이며 자바 개발자라면 빌더를 사용하면 된다.
	 *
	 * @constructor 정적 위치를 사용하는 생성자
	 * @param x       X 좌표
	 * @param y       Y 좌표
	 * @param width   단추 너비
	 * @param height  단추 높이
	 * @param caption 단추 라벨
	 * @param skin    단추의 스킨(텍스처 묶음)
	 * @param tint    단추의 색 오버레이
	 * @param onClick 단추를 눌렀을 때 실행할 서브루틴
	 */
	constructor(x: Float, y: Float, width: Float, height: Float = 25f, caption: String, skin: Skin, tint: Color = Color.WHITE, onClick: Runnable = {}) : this({ x }, { y }, { width }, { height }, caption, skin, tint, onClick);

	init {
		this.accessKey = accessKeyMatch.find(caption)?.value?.get(1)?.uppercaseChar();
		this.caption = caption.replaceFirst(accessKeyMatch, "$1");
	}

	override fun update(delta: Float) {
		detectAccessKeyPress();
	}

	override fun onMouseMove(x: Int, y: Int): Boolean {
		if(!isEnabled || !isVisible) return false;
		isHover = isMouseOver(x, y);
		return true;
	}

	override fun onTouchDown(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		if(!isEnabled || !isVisible) return false;
		if(button != Input.LEFT_MOUSE) return false;
		if(!isMouseOver(x, y)) return false;
		isPressed = true;
		currentPointer = pointer;
		skin.pressSound?.play();
		return true;
	}

	override fun onTouchUp(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		if(!isEnabled || !isVisible) return false;
		if(button != Input.LEFT_MOUSE) return false;
		if(pointer != currentPointer) return false;
		isPressed = false;
		currentPointer = -1;
		if(isMouseOver(x, y)) {
			skin.releaseSound?.play();
			onClick.run();
		} else {
			isHover = false;
		}
		return true;
	}

	private inline fun isMouseOver(mouseX: Int, mouseY: Int): Boolean {
		val mouseY = Window.height - mouseY;
		val x = getX();
		val y = getY();
		val width = getWidth();
		val height = getHeight();
		return mouseX >= x && mouseX <= x + width && mouseY >= y && mouseY <= y + height;
	}

	override fun draw(batch: SpriteBatch) {
		val x = getX();
		val y = getY();
		val width = getWidth();
		val height = getHeight();

		val fontColor =
			if(!isEnabled)
				skin.disabledCaptionColor
			else if(isPressed)
				skin.pressedCaptionColor
			else if(isHover)
				skin.hoverCaptionColor
			else
				skin.captionColor;

		val texture =
			if(!isEnabled)
				skin.disabled
			else if(isPressed)
				skin.pressed
			else if(isHover)
				skin.hover
			else
				skin.normal;

		if(isEnabled) batch.color = tint;
		texture.draw(batch, x, y, width, height);
		batch.color = Color.WHITE;
		drawText(batch, font, caption, x, y + height * 0.5f + 6f, fontColor, 1.0f, width, Align.center);
	}

	/**
	 * 현재 프레임에서 바로 가기 키 처리
	 */
	private fun detectAccessKeyPress() {
		if(!isEnabled || !isVisible) return;
		if(accessKey != null && Input.isKeyJustPressed(accessKey.code - 36))
			onClick.run();
	}

	/**
	 * 단추를 누를 수 있게 한다.
	 */
	fun enable() {
		isEnabled = true;
	}

	/**
	 * 단추를 누를 수 없게 한다.
	 */
	fun disable() {
		isEnabled = false;
	}

	companion object {
		private val accessKeyMatch = Regex("[&]([A-Za-z])");
	}

	/**
	 * 단추의 스킨이다.
	 *
	 * @property normal               기본 상태에서의 9-patch 텍스처
	 * @property hover                마우스를 올렸을 때의 9-patch 텍스처
	 * @property pressed              누르고 있는 동안의 9-patch 텍스처
	 * @property disabled             비활성화된 단추의 9-patch 텍스처
	 * @property captionColor         단추 글자 색
	 * @property hoverCaptionColor    마우스를 올렸을 때 단추 글자 색
	 * @property pressedCaptionColor  누르고 있을 때 단추 글자 색
	 * @property disabledCaptionColor 비활성화된 단추 글자 색
	 * @param    font                 단추 글자 글꼴 - 이 글꼴은 종료 시 개발자가 수동으로 dispose해야 한다.
	 * @property pressSound           단추를 눌렀을 때의 효과음
	 * @property releaseSound         단추를 놓았을 때의 효과음
	 */
	class Skin(@JvmField val normal: NinePatch, @JvmField val hover: NinePatch, @JvmField val pressed: NinePatch, @JvmField val disabled: NinePatch, @JvmField val captionColor: Color, @JvmField val hoverCaptionColor: Color, @JvmField val pressedCaptionColor: Color, @JvmField val disabledCaptionColor: Color, font: BitmapFont?, @JvmField val pressSound: Sound?, @JvmField val releaseSound: Sound?) : Disposable {
		/**
		 * 단추의 글꼴
		 */
		@JvmField val font: BitmapFont;
		@JvmField @JvmSynthetic internal val fontDisposable: Boolean;

		constructor(normal: NinePatch) : this(normal, normal, normal, normal, DEFAULT_CAPTION_COLOR, DEFAULT_CAPTION_COLOR, DEFAULT_CAPTION_COLOR, DEFAULT_DISABLED_CAPTION_COLOR, null, null, null);

		constructor(normal: NinePatch, captionColor: Color) : this(normal, normal, normal, normal, captionColor, captionColor, captionColor, DEFAULT_DISABLED_CAPTION_COLOR, null, null, null);

		constructor(normal: NinePatch, captionColor: Color, hoverCaptionColor: Color, pressedCaptionColor: Color, disabledCaptionColor: Color) : this(normal, normal, normal, normal, captionColor, hoverCaptionColor, pressedCaptionColor, disabledCaptionColor, null, null, null);

		constructor(normal: NinePatch, hover: NinePatch, pressed: NinePatch, disabled: NinePatch) : this(normal, hover, pressed, disabled, DEFAULT_CAPTION_COLOR, DEFAULT_CAPTION_COLOR, DEFAULT_CAPTION_COLOR, DEFAULT_DISABLED_CAPTION_COLOR, null, null, null);

		constructor(normal: NinePatch, hover: NinePatch, pressed: NinePatch, disabled: NinePatch, captionColor: Color) : this(normal, hover, pressed, disabled, captionColor, captionColor, captionColor, DEFAULT_DISABLED_CAPTION_COLOR, null, null, null);

		constructor(normal: NinePatch, hover: NinePatch, pressed: NinePatch, disabled: NinePatch, captionColor: Color, hoverCaptionColor: Color, pressedCaptionColor: Color, disabledCaptionColor: Color) : this(normal, hover, pressed, disabled, captionColor, hoverCaptionColor, pressedCaptionColor, disabledCaptionColor, null, null, null);

		constructor(normal: NinePatch, hover: NinePatch, pressed: NinePatch, disabled: NinePatch, captionColor: Color, hoverCaptionColor: Color, pressedCaptionColor: Color, disabledCaptionColor: Color, font: BitmapFont?) : this(normal, hover, pressed, disabled, captionColor, hoverCaptionColor, pressedCaptionColor, disabledCaptionColor, font, null, null);

		init {
			if(font == null) {
				this.font = BitmapFont();
				fontDisposable = true;
			} else {
				this.font = font;
				fontDisposable = false;
			}
		}

		override fun dispose() {
			if(fontDisposable)
				font.dispose();
		}

		companion object {
			private val DEFAULT_CAPTION_COLOR = Color.BLACK;
			private val DEFAULT_DISABLED_CAPTION_COLOR = Color.GRAY;
		}
	}

	/**
	 * 단추 빌더 (자바 개발자 전용)
	 *
	 * @constructor 동적 크기를 사용하는 위젯
	 * @param x      X 좌표 계산 함수
	 * @param y      Y 좌표 계산 함수
	 * @param width  단추 너비 계산 함수
	 * @param height 단추 높이 계산 함수
	 */
	@JavaOnly class Builder(private val x: Widget.DimensionSupplier, private val y: Widget.DimensionSupplier, private val width: Widget.DimensionSupplier, private val height: Widget.DimensionSupplier) {
		private var caption = "";
		private lateinit var buttonSkin: Skin;  // Overload resolution ambiguity between candidates 때문에 변수명 다르게
		private var color = Color.WHITE;
		private var clickHandler: Runnable = {};

		/**
		 * 단추 빌더 (자바 개발자 전용)
		 *
		 * @constructor 정적 크기를 사용하는 위젯
		 * @param x      X 좌표
		 * @param y      Y 좌표
		 * @param width  단추 너비
		 * @param height 단추 높이
		 */
		constructor(x: Float, y: Float, width: Float, height: Float) : this({ x }, { y }, { width }, { height });

		fun caption(caption: String): Builder {
			this.caption = caption;
			return this;
		}

		fun skin(skin: Skin): Builder {
			this.buttonSkin = skin;
			return this;
		}

		fun color(color: Color): Builder {
			this.color = color;
			return this;
		}

		fun onClick(handler: Runnable): Builder {
			this.clickHandler = handler;
			return this;
		}

		fun build(): Button {
			if(!::buttonSkin.isInitialized)
				throw IllegalStateException("skin is not set");
			return Button(x, y, width, height, caption, buttonSkin, color, clickHandler);
		}
	}
}
