@file:JvmName("Utils")
package io.potatogun.gdxhelper.util;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Application.ApplicationType;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Align;
import com.badlogic.gdx.utils.Array as GdxArray;
import com.badlogic.gdx.utils.CharArray;
import com.badlogic.gdx.utils.Sort;
import com.badlogic.gdx.utils.TimeUtils;

import io.potatogun.gdxhelper.Game;

/**
 * libGDX에서 제공하는 정렬기
 */
@JvmField val sorter = Sort.instance();
val isMobile: Boolean
	inline get() = Gdx.app.type.let { type -> type === ApplicationType.Android || type === ApplicationType.iOS };

/**
 * 초를 X' XX''로 변환한다.
 *
 * @param seconds 초
 * @return 변환된 문자열
 */
inline fun parseSeconds(seconds: Int): String = parseSeconds(seconds, "'", "\"");

/**
 * 초를 X분 X초로 변환한다.
 *
 * @param seconds       초
 * @param minutesSuffix 분 표기
 * @param secondsSuffix 초 표기
 * @param separator     분과 초 사이의 구분자
 * @return 변환된 문자열
 */
@JvmOverloads inline fun parseSeconds(seconds: Int, minutesSuffix: String, secondsSuffix: String, separator: String = " "): String {
	return if(seconds < 60) "${seconds}$secondsSuffix" else "${seconds / 60}$minutesSuffix$separator${seconds % 60}$secondsSuffix";
}

/**
 * 초를 X' XX''로 변환한다.
 *
 * @param seconds 초
 * @param output  변환된 문자열
 */
inline fun parseSeconds(seconds: Int, output: CharArray) = parseSeconds(seconds, "'", "\"", output = output);

/**
 * 초를 X분 X초로 변환한다.
 *
 * @param seconds       초
 * @param minutesSuffix 분 표기
 * @param secondsSuffix 초 표기
 * @param separator     분과 초 사이의 구분자
 * @param output        변환된 문자열
 * @param append        문자열을 안 덮어쓸지의 여부
 */
@JvmOverloads fun parseSeconds(seconds: Int, minutesSuffix: String, secondsSuffix: String, separator: String = " ", output: CharArray, append: Boolean = false) {
	if(!append)
		output.clear();

	if(seconds < 60) {
		output.append(seconds);
		output.append(secondsSuffix);
	} else {
		output.append(seconds / 60);
		output.append(minutesSuffix);
		output.append(separator);
		output.append(seconds % 60);
		output.append(secondsSuffix);
	}
}

/**
 * R, G, B 값을 받아 Color 객체로 변환한다.
 *
 * @param r 빨강 (0~255)
 * @param g 초록 (0~255)
 * @param b 파랑 (0~255)
 * @param a 알파 (0.0~1.0)
 * @return 변환된 색 객체
 * @throws IllegalArgumentException 색 값이 잘못된 경우
 */
@JvmOverloads inline fun rgb(r: Int, g: Int, b: Int, a: Float = 1.0f): Color {
	return Color(r / 255f, g / 255f, b / 255f, a);
}

/**
 * 텍스트 그리기
 *
 * 주의: y 축은 위쪽이 크다. '위쪽'에 글자를 쓰려면 y = screenHeight-10 처럼.
 *
 * @param batch 그리기 도구
 * @param font  글꼴
 * @param text  출력할 메시지
 * @param x     X 위치
 * @param y     Y 위치
 * @param color 글자 색
 * @param scale 글자 크기(배)
 * @param width 텍스트 상자의 크기, 0은 자동 (오른쪽이나 가운데 정렬 시 반드시 필요, 이때는 0 불가)
 * @param align 글자 정렬(없으면 왼쪽 정렬)
 */
@JvmOverloads fun drawText(batch: SpriteBatch, font: BitmapFont, text: CharSequence, x: Float, y: Float, color: Color = Color.WHITE, scale: Float = 1f, width: Float = 0f, align: Int = Align.left) {
	val skipBatch = batch.isDrawing();
	font.color = color;
	font.data.setScale(scale);
	if(!skipBatch) batch.begin();
	if(width != 0f)
		font.draw(batch, text, x, y, width, align, false);
	else
		font.draw(batch, text, x, y);
	if(!skipBatch) batch.end();
}

/**
 * 지정한 libGDX 배열을 지정한 비교기를 이용하여 정렬한다.
 *
 * @param array      정렬할 배열
 * @param comparator 비교기
 */
inline fun <T> sortWith(array: GdxArray<T>, comparator: Comparator<T>) {
	sorter.sort(array, comparator);
}

/**
 * 현재 유닉스 시간(초 단위)을 가져온다.
 */
inline fun getTime(): Double = (TimeUtils.millis() * 0.001);

/**
 * 예외를 무시하고 서브루틴을 실행한다. (코틀린 전용)
 *
 * Throwable이 아닌 Exception을 catch하기 때문에 예외가 아닌 오류(AbstractMethodError 등)는 잡지 않는다.
 *
 * 코틀린의 runCatching은 디컴파일해서 확인한 결과 주변에 쓸 데 없는 코드들이 달라붙으므로 그냥 실행만 하는 게 목적이면 이 함수를 사용한다.
 *
 * @param callback 실행할 서브루틴
 */
@JvmSynthetic inline fun safeRun(callback: () -> Unit) {
	try {
		callback();
	} catch(e: Exception) {}
}

/**
 * 예외를 무시하고 서브루틴을 실행한다. (자바 전용)
 *
 * Throwable이 아닌 Exception을 catch하기 때문에 예외가 아닌 오류(AbstractMethodError 등)는 잡지 않는다.
 *
 * 사용을 권장하지 않는다.
 *
 * @param callback 실행할 서브루틴
 */
@Deprecated(message = "using this function is discouraged due to lambda overhead such as variable capturing; manually use the try..catch block", level = DeprecationLevel.WARNING)
@SinceKotlin("9999.9")
fun safeRun(callback: Runnable) {
	safeRun(callback::run);
}

/**
 * 지정한 종류의 예외를 무시하고 서브루틴을 실행한다. (코틀린 전용)
 *
 * @param callback 실행할 서브루틴
 */
@JvmSynthetic
@JvmName("safeRunFrom")
inline fun <reified T : Throwable> safeRun(callback: () -> Unit) {
	try {
		callback();
	} catch(e: T) {}
}

/**
 * 지정한 종류의 예외를 무시하고 서브루틴을 실행한다. (자바 전용)
 *
 * 사용을 권장하지 않는다.
 *
 * @param callback 실행할 서브루틴
 */
@Deprecated(message = "using this function is discouraged due to lambda overhead such as variable capturing; manually use the try..catch block", level = DeprecationLevel.WARNING)
@SinceKotlin("9999.9")
fun <T : Throwable> safeRunFrom(throwable: Class<T>, callback: Runnable) {
	try {
		callback.run();
	} catch(e: Throwable) {
		if(!throwable.isInstance(e))
			throw e;
	}
}

/**
 * 비프음을 재생한다.
 *
 * Windows 2000/XP/Vista에서는 컴퓨터에 비프음을 재생할 수 있는 PC스피커(부저)가 달려 있어야 들을 수 있다.
 */
inline fun beep() {
	print("");
}

/**
 * 비프음을 두 번 재생한다.
 *
 * Windows 2000/XP/Vista에서는 컴퓨터에 비프음을 재생할 수 있는 PC스피커(부저)가 달려 있어야 들을 수 있다.
 */
inline fun beep2() {
	print("");
}

/**
 * 비프음을 세 번 재생한다.
 *
 * Windows 2000/XP/Vista에서는 컴퓨터에 비프음을 재생할 수 있는 PC스피커(부저)가 달려 있어야 들을 수 있다.
 */
inline fun beep3() {
	print("");
}

/**
 * 비프음을 지정한 횟수만큼 재생한다.
 *
 * Windows 2000/XP/Vista에서는 컴퓨터에 비프음을 재생할 수 있는 PC스피커(부저)가 달려 있어야 들을 수 있다.
 *
 * @param count 비프 횟수
 * @throws IllegalArgumentException 횟수가 잘못된 경우
 */
inline fun beep(count: Int) {
	print("".repeat(count));
}

/**
 * 현재 게임 인스턴스를 동적으로 가져온다.
 *
 * @throws NullPointerException 프로그램 자체가 초기화되기 전에 접근할 경우.
 */
inline fun getGameInstance(): Game = Gdx.app.applicationListener as Game;

/**
 * 현재 게임 인스턴스를 동적으로 가져온다.
 *
 * @param T 게임 인스턴스 자료형
 * @throws ClassCastException   자료형이 일치하지 않을 때
 * @throws NullPointerException 프로그램 자체가 초기화되기 전에 접근할 경우.
 */
@JvmSynthetic @JvmName("getGameInstanceOf") inline fun <reified T : Game> getGameInstance(): T = Gdx.app.applicationListener as T;

@JvmSynthetic inline fun <reified T> Any?.takeIfInstance(): T? = this as? T;
