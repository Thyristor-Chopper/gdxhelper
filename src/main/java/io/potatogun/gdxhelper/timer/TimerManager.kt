package io.potatogun.gdxhelper.timer;

import com.badlogic.gdx.utils.Array as GdxArray;
import com.badlogic.gdx.utils.IdentitySet;

import io.potatogun.gdxhelper.collections.invoke;
import io.potatogun.gdxhelper.collections.toArray;
import io.potatogun.gdxhelper.util.ArraySuppliers;
import io.potatogun.gdxhelper.util.Updatable;

import java.util.function.BooleanSupplier;

/**
 * 타이머 객체 관리자
 *
 * @property condition 전역 갱신 조건
 */
class TimerManager @JvmOverloads constructor(private val condition: BooleanSupplier? = null) : Updatable {
	private val timers = IdentitySet<Timer>(16);
	private val iterableClone = GdxArray<Timer>(false, 16, ArraySuppliers.timer);

	/**
	 * 타이머를 등록한다.
	 *
	 * @param timer 등록할 타이머
	 * @return 성공 여부(중복 시 실패)
	 */
	fun register(timer: Timer): Boolean = timers.add(timer);

	/**
	 * 타이머 등록을 해제한다.
	 *
	 * @param timer 제거할 타이머
	 * @return 성공 여부
	 */
	fun unregister(timer: Timer): Boolean = timers.remove(timer);

	/**
	 * 타이머가 등록됐는지 확인한다.
	 *
	 * @param timer 확인할 타이머
	 * @return 등록 여부
	 */
	fun isRegistered(timer: Timer): Boolean = timers.contains(timer);

	/**
	 * 타이머를 갱신한다.
	 *
	 * @param delta 직전 프레임과의 시간 간격(초)
	 */
	override fun update(delta: Float) {
		// 전역 조건 검사
		if(condition != null && !condition.getAsBoolean()) return;

		if(timers.size <= 0) return;

		// 순회 중 제거 튕김을 방지하기 위해 사본에서 순회
		timers.toArray(iterableClone);

		// 각 타이머 갱신
		for(i in 0 until iterableClone.size) {
			val timer = iterableClone(i);
			val condition = timer.condition;
			if(condition == null || condition.getAsBoolean()) {
				timer.update(delta);
				if(timer.executed)
					timers.remove(timer);
			}
		}

		// 참조 누수 방지
		iterableClone.clear();
	}

	/**
	 * 등록된 모든 타이머를 해제한다.
	 */
	fun clearTimers() {
		timers.clear();
		// 자바 가상머신이 gc 해주길...
		//   참 소멸자 개념이랑 C++처럼 수동으로 delete하는 게 왜 없냐...
	}
}
