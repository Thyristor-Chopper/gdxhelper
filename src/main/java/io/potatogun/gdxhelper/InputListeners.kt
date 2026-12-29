package io.potatogun.gdxhelper;

import com.badlogic.gdx.ApplicationListener;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.InputProcessor;
import com.badlogic.gdx.utils.Array as GdxArray;
import com.badlogic.gdx.utils.Disposable;

import io.potatogun.gdxhelper.collections.WeakMutableSet;
import io.potatogun.gdxhelper.collections.invoke;
import io.potatogun.gdxhelper.collections.toArray;
import io.potatogun.gdxhelper.screen.Screen;
import io.potatogun.gdxhelper.util.ArraySuppliers;
import io.potatogun.gdxhelper.util.Input;
import io.potatogun.gdxhelper.util.InputListener;
import io.potatogun.gdxhelper.util.getGameInstance;

import java.util.WeakHashMap;

/**
 * 입력 감시자 관리자
 */
object InputListeners : InputProcessor, Disposable {
	// 입력 이벤트 감지기 관련
	private val inputListeners = WeakMutableSet<InputListener>();
	private val listenerConditions = WeakHashMap<InputListener, ListenerCondition>();
	private val activeScreenListeners = WeakMutableSet<Screen>();  // 현재 화면이 아니어도 입력을 감지할 수 있는 화면
	private val iterableClone = GdxArray<InputListener>(false, 16, ArraySuppliers.inputListener);  // 순회용 사본

	inline fun init() {  // 아직 한 줄짜리라 인라인
		Gdx.input.setInputProcessor(this);
	}

	/**
	 * 입력 감시자를 등록한다.
	 *
	 * @param listener  감시자
	 * @param condition 이벤트 수신 조건
	 */
	@JvmOverloads fun register(listener: InputListener, condition: ListenerCondition? = null) {
		inputListeners.add(listener);
		if(condition != null)
			listenerConditions.put(listener, condition);
	}

	/**
	 * 화면형 입력 감시자를 등록한다.
	 *
	 * @param listener     감시자
	 * @param alwaysActive 거짓이면 현재 화면인 경우에만 감시
	 * @param condition    이벤트 수신 조건
	 */
	@JvmOverloads fun <ScreenInputListener> register(listener: ScreenInputListener, alwaysActive: Boolean = false, condition: ListenerCondition? = null) where ScreenInputListener : InputListener, ScreenInputListener : Screen {
		register(listener, condition);
		if(alwaysActive)
			activeScreenListeners.add(listener);
	}

	/**
	 * 입력 감시자를 등록 해제한다.
	 *
	 * @param listener 감시자
	 */
	fun unregister(listener: InputListener) {
		inputListeners.remove(listener);
		listenerConditions.remove(listener);
		if(listener is Screen)
			activeScreenListeners.remove(listener);
	}

	override fun scrolled(amountX: Float, amountY: Float): Boolean = forEachListeners { it.onScroll(amountX, amountY) };

	override fun keyDown(code: Int): Boolean = forEachListeners { it.onKeyDown(code) };

	override fun keyUp(code: Int): Boolean = forEachListeners { it.onKeyUp(code) };

	override fun mouseMoved(x: Int, y: Int): Boolean {
		val mouseX = (x * Input.xMultiplier).toInt();
		val mouseY = (y * Input.yMultiplier).toInt();
		return forEachListeners { it.onMouseMove(mouseX, mouseY) };
	}

	override fun touchDragged(x: Int, y: Int, pointer: Int): Boolean {
		val mouseX = (x * Input.xMultiplier).toInt();
		val mouseY = (y * Input.yMultiplier).toInt();
		return forEachListeners { it.onTouchDrag(mouseX, mouseY, pointer) };
	}

	override fun touchDown(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		val mouseX = (x * Input.xMultiplier).toInt();
		val mouseY = (y * Input.yMultiplier).toInt();
		return forEachListeners { it.onTouchDown(mouseX, mouseY, pointer, button) };
	}

	override fun touchUp(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		val mouseX = (x * Input.xMultiplier).toInt();
		val mouseY = (y * Input.yMultiplier).toInt();
		return forEachListeners { it.onTouchUp(mouseX, mouseY, pointer, button) };
	}

	override fun touchCancelled(x: Int, y: Int, pointer: Int, button: Int): Boolean {
		val mouseX = (x * Input.xMultiplier).toInt();
		val mouseY = (y * Input.yMultiplier).toInt();
		return forEachListeners { it.onTouchCancel(mouseX, mouseY, pointer, button) };
	}

	override fun keyTyped(char: Char): Boolean = forEachListeners { it.onKeyType(char) };

	private inline fun forEachListeners(crossinline callback: (InputListener) -> Boolean): Boolean {
		if(inputListeners.isEmpty()) return false;
		val game = getGameInstance();
		var processed = false;
		inputListeners.toArray(iterableClone);
		for(i in 0 until iterableClone.size) {
			val listener = iterableClone(i);
			val condition = listenerConditions[listener];
			val conditionMet = condition == null || condition.test(listener, game);
			val listenable = (listener !is Screen || activeScreenListeners.contains(listener) || game.screen === listener);
			if(listenable && conditionMet)
				processed = callback(listener) || processed;
		}
		iterableClone.clear();
		return processed;
	}

	override fun dispose() {
		inputListeners.clear();
		listenerConditions.clear();
		activeScreenListeners.clear();
		Gdx.input.setInputProcessor(null);
	}

	/**
	 * 입력 감시자가 이벤트를 수신할 수 있는지를 반환하는 람다함수
	 */
	fun interface ListenerCondition {
		fun test(listener: InputListener, game: ApplicationListener): Boolean;
	}
}
