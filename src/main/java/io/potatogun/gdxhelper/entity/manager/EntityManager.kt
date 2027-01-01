package io.potatogun.gdxhelper.entity.manager;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array as GdxArray;
import com.badlogic.gdx.utils.Disposable;

import io.potatogun.gdxhelper.collections.View;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.util.Updatable;

/**
 * 개체 관리자 인터페이스
 */
interface EntityManager : Disposable, Updatable {
	/**
	 * 개체 목록 읽기 전용 상호작용 뷰
	 * 
	 * 코틀린에서는 entityManager.view, 자바에서는 entityManager.view()로 접근한다.
	 */
	@Suppress("INAPPLICABLE_JVM_NAME")
	@get:JvmName("view")
	val view: View<Entity>;

	/**
	 * 개체를 등록한다. 구현자는 개체의 자원이 살아있는지 확인하고 동일 월드에 속한 개체인지 확인해야 한다.
	 *
	 * 대기열을 사용하여 구현해야 한다.
	 *
	 * @param entity 등록할 개체
	 * @return 성공 여부(중복 시 실패)
	 * @throws IllegalStateException 추가하려는 개체가 다른 월드에 속해 있거나 개체의 자원이 이미 해제됐을 때
	 */
	fun add(entity: Entity): Boolean;

	/**
	 * 개체를 제거한다.
	 *
	 * 대기열을 사용하여 구현해야 한다.
	 *
	 * @param entity 제거할 개체
	 * @return 성공 여부
	 */
	fun remove(entity: Entity): Boolean;

	/**
	 * 개체 등록, 제거 대기열을 반영한다.
	 */
	fun commit();

	/**
	 * 이동한 개체의 새 위치에 맞게 데이타를 갱신한다.
	 *
	 * @param entity 갱신할 개체
	 */
	fun updatePosition(entity: Entity) {}

	/**
	 * 기준 개체의 주변 개체를 가져온다. (편의 버전)
	 *
	 * 구현자는 기준 개체는 제외해야 한다.
	 *
	 * 구현체마다 주변의 기준은 다를 수 있다.
	 *
	 * @param base        기준 개체
	 * @param maxDistance 최대 거리
	 * @return 주변 개체들의 배열
	 */
	fun getNearby(base: Entity, maxDistance: Float): GdxArray<Entity>;

	/**
	 * 현재 개체의 주변 개체를 가져온다. (GC 방지 버전)
	 *
	 * 구현자는 기준 개체는 제외해야 한다.
	 *
	 * 구현체마다 주변의 기준은 다를 수 있다.
	 *
	 * @param base        기준 개체
	 * @param maxDistance 최대 거리
	 * @param output      주변 개체들의 배열
	 */
	fun getNearby(base: Entity, maxDistance: Float, output: GdxArray<Entity>);

	/**
	 * 등록된 모든 객체를 그린다.
	 *
	 * 개체의 서브클래스의 draw()는 '자기 위치에 그려라'만 구현하면 되고,
	 *   카메라가 움직이든 말든 신경 쓸 필요가 없다.
	 *
	 * @param batch 이미지를 화면에 찍어주는 도구
	 */
	fun draw(batch: SpriteBatch);

	/**
	 * 등록된 모든 개체에게 'update(delta) 한 프레임 진행'을 시킨다.
	 *   개체 관리자 자체도 갱신사항이 있다면 여기서 처리하면 된다.
	 *
	 * 갱신 이후 commit()도 호출하여 추가/제거 대기열을 처리한다.
	 *
	 * @param delta 직전 프레임과의 시간 간격(초)
	 */
	override fun update(delta: Float);

	/**
	 * 등록된 개체들의 자원을 해제한다.
	 */
	override fun dispose();
}
