package io.potatogun.gdxhelper.entity;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.math.Intersector;
import com.badlogic.gdx.math.Polygon;
import com.badlogic.gdx.utils.Disposable;

import io.potatogun.gdxhelper.Window;
import io.potatogun.gdxhelper.collections.ArrayView;
import io.potatogun.gdxhelper.position.ObservablePosition;
import io.potatogun.gdxhelper.position.Position;
import io.potatogun.gdxhelper.util.Input;
import io.potatogun.gdxhelper.util.Updatable;
import io.potatogun.gdxhelper.util.safeDispose;
import io.potatogun.gdxhelper.world.World;

import java.lang.Math.toDegrees;

import kotlin.math.atan2;

/**
 * 게임에 등장하는 개체의 공통 부모
 *
 * 월드는 이 Entity형으로만 개체들을 관리한다.
 *   즉, 우리가 Player든 Bullet이든 'Entity를 상속'하기만 하면
 *   월드의 개체 관리자가 자동으로 update/draw/제거까지 해준다(다형성).
 *
 * @param    world   개체가 속한 월드
 * @property name    개체 표시 이름
 * @param    x       개체의 처음 X 위치
 * @param    y       개체의 처음 Y 위치
 * @property width   가로 크기
 * @property height  세로 크기
 * @property texture 개체 텍스처(없을 수도 있음)
 */
abstract class Entity(world: World? = null, val name: String, x: Float = 0f, y: Float = 0f, @JvmField val width: Float, @JvmField val height: Float, @JvmField protected val texture: Texture? = null) : Disposable, Updatable {
	/**
	 * 개체가 속한 월드
	 */
	var world: World? = world
		set(newWorld) {
			val previousWorld = field;

			// 동일 값이면 패스
			if(previousWorld === newWorld) return;

			// 개체 관리자에 등록됐는지 먼저 확인
			val wasRegistered: Boolean;
			if(previousWorld != null) {
				val entityView = previousWorld.entities.view;
				wasRegistered = if(entityView is ArrayView) entityView.contains(this, true) else entityView.contains(this);
			} else {
				wasRegistered = false;
			}

			// 등록됐다면 월드 이동 (1)
			if(wasRegistered && previousWorld != null)  // wasRegistered이 참이 되는 조건은 위를 보면 알겠지만 previousWorld가 not null여야 함 (Intrinsics.checkNotNull이 생기는 거 때문에 넣음)
				previousWorld.entities.remove(this);

			// 새 월드 할당
			field = newWorld;

			// 등록됐다면 월드 이동 (2)
			if(wasRegistered && newWorld != null)
				newWorld.entities.add(this);

			// 별칭에 반영
			level = newWorld;
		};
	/**
	 * 자바 개발자가 자식 클래스(구현체) 내에서 getWorld()하는 번거로움이나 오버헤드를 줄이기 위한 별칭
	 *
	 * var이지만 직접 변경하면 안 되고 반드시 setWorld를 사용해야 한다.
	 *
	 * 외부에서는 여전히 getWorld()/setWorld(world)를 사용한다.
	 */
	@JvmField protected var level: World? = world;
	/**
	 * draw에서 사용하는 절반 가로 길이 캐시
	 */
	private val halfWidth = width * 0.5f;
	/**
	 * draw에서 사용하는 절반 세로 길이 캐시
	 */
	private val halfHeight = height * 0.5f;
	/**
	 * 개체의 평면좌표 위치
	 *
	 * 자바에서도 entity.position.getX() 등으로 자연스럽게 접근하기 위해 @JvmField이다.
	 */
	@JvmField val position = ObservablePosition(x, y).apply {
		attachObserver { x, y ->
			polygon.setPosition(x, y);
			this@Entity.world?.let { it.entities.updatePosition(this@Entity) };
		};
	};
	// x과 y를 필드로 바로 노출 (내부적으로 position과 상호작용)
	/**
	 * 개체의 현재 X 좌표
	 *
	 * 자바에서는 이걸 쓰면 오버헤드만 더 생기므로(인라인 함수 미지원) entity.position.getX()로 할 것.
	 */
	var x: Float
		@JvmSynthetic inline get() = position.x
		@JvmSynthetic inline set(value) { position.x = value };
	/**
	 * 개체의 현재 Y 좌표
	 * 
	 * 자바에서는 entity.position.getY()로 할 것.
	 */
	var y: Float
		@JvmSynthetic inline get() = position.y
		@JvmSynthetic inline set(value) { position.y = value };
	/**
	 * Freezable 월드에서 시간 정지 영향을 받는지의 여부
	 */
	open val isUpdatableWhileFrozen = false;
	/**
	 * 텍스처 회전 각도
	 */
	private var rotation = 0f
		set(value) {
			val normalized = ((value % 360) + 360) % 360;
			field = normalized;
			polygon.setRotation(normalized);
		};
	/**
	 * 개체 오버레이 색 - (흰색: 원래 텍스처 색 그대로 사용)
	 */
	protected open val tint = Color.WHITE;
	/**
	 * 개체의 투명도
	 *
	 * 주의: tint가 공유 객체(기본값인 Color.WHITE도 포함)인 경우 이 값을 직접 변경하면 안 된다.
	 */
	protected var opacity: Float
		inline get() = tint.a
		inline set(value) {
			if(value < 0f) tint.a = 0f;
			else if(value > 1f) tint.a = 1f;
			else tint.a = value;
		};
	/**
	 * 자원이 해제됐는지의 여부
	 */
	@get:JvmSynthetic internal var isDisposed = false
		private set;
	/**
	 * 중심점의 X 좌표
	 */
	protected var originOffsetX = 0f
		private set;
	/**
	 * 중심점의 Y 좌표
	 */
	protected var originOffsetY = 0f
		private set;
	/**
	 * 이 개체가 차지하는 영역. 이 개체는 mutable하기 떄문에 외부 수정을 방지하고자 internal이고 외부 노출용이 아니기 떄문에 `@JvmField`이다.
	 */
	@JvmField @JvmSynthetic internal val polygon = Polygon(floatArrayOf(-halfWidth, -halfHeight, halfWidth, -halfHeight, halfWidth, halfHeight, -halfWidth, halfHeight)).apply {
		setPosition(x, y);
	};

	/**
	 * 중심점의 X 오프셋을 설정한다.
	 *
	 * @param x X 오프셋
	 */
	protected fun setOriginOffsetX(x: Float) {
		originOffsetX = x;
		updateOrigin();
	}

	/**
	 * 중심점의 Y 오프셋을 설정한다.
	 *
	 * @param y Y 오프셋
	 */
	protected fun setOriginOffsetY(y: Float) {
		originOffsetY = y;
		updateOrigin();
	}

	/**
	 * 중심점의 X와 Y 오프셋을 설정한다.
	 *
	 * @param x X 오프셋
	 * @param y Y 오프셋
	 */
	protected fun setOriginOffset(x: Float, y: Float) {
		originOffsetX = x;
		originOffsetY = y;
		updateOrigin();
	}

	// 한 줄짜리 함수라 인라인
	private inline fun updateOrigin() {
		polygon.setOrigin(originOffsetX, originOffsetY);
	}

	/**
	 * 매 프레임 호출되어 자신을 그린다.
	 *   하위 클래스는 이 함수를 override하여 상황에 따라 텍스처나 오버레이 색을 달리하여 super.draw(SpriteBatch, Texture, Color)를 호출할 수 있다.
	 * 
	 * @param batch 이미지(Texture)를 화면에 찍어주는 도구
	 */
	open fun draw(batch: SpriteBatch) {
		draw(batch, null, null);
	}

	/**
	 * 매 프레임 호출되어 자신을 그린다.
	 *   자식 클래스에서 draw(SpriteBatch)를 override하여 상황에 맞는 텍스처를 지정하여
	 *   개체에 등록된 기본 텍스처 대신에 쓸 텍스처를 textureOverride로 넘길 수 있다.
	 *
	 * @param batch           이미지(Texture)를 화면에 찍어주는 도구
	 * @param textureOverride 대신 사용할 텍스처 (null: 기본 텍스처 사용)
	 * @param tintOverride    대신 사용할 오버레이 색 (null: 기본 오버레이 색 사용)
	 */
	protected open fun draw(batch: SpriteBatch, textureOverride: Texture?, tintOverride: Color?) {
		val texture = textureOverride ?: this.texture;
		texture?.let {
			batch.color = tintOverride ?: this.tint;
			batch.draw(it, x - halfWidth, y - halfHeight, halfWidth + originOffsetX, halfHeight + originOffsetY, width, height, 1f, 1f, rotation, 0, 0, texture.width, texture.height, false, false);
			batch.color = Color.WHITE;
		};

		/*
		// 디버그 - 개체의 충돌 감지 사각형 경계를 보여준다.
		batch.end();
		val shapeRenderer = com.badlogic.gdx.graphics.glutils.ShapeRenderer();
		shapeRenderer.setProjectionMatrix(world.getProjectionMatrix());
		shapeRenderer.begin(com.badlogic.gdx.graphics.glutils.ShapeRenderer.ShapeType.Line);
		shapeRenderer.setColor(Color.YELLOW);
		shapeRenderer.polygon(polygon.getTransformedVertices());
		shapeRenderer.end();
		shapeRenderer.dispose();
		batch.begin();
		*/
	}

	/**
	 * 다른 객체와 충돌했는지 검사한다.
	 *
	 * 두 사각형 영역이 한 픽셀이라도 겹치면 true.
	 *   더 정밀한 판정(원, 다각형, 픽셀 단위)이 필요하면 서브클래스에서
	 *   별도 메서드를 만들거나 이 메서드를 override해서 바꿀 수 있다.
	 *
	 * @param other 비교 대상
	 * @return 충돌하면 true
	 */
	open fun collidesWith(other: Entity): Boolean = Intersector.overlapConvexPolygons(polygon, other.polygon);

	/**
	 * 다른 개체와의 거리 (몸 중앙 기준)
	 *
	 * @param other 대상 개체
	 * @return 떨어진 거리
	 */
	inline fun distanceTo(other: Entity): Float = position.distanceTo(other.position);

	/**
	 * 회전 각도를 구한다.
	 *
	 * @return 회전 각도
	 */
	fun getRotationAngle(): Float = rotation;

	/**
	 * 특정 개체를 향해 회전한다.
	 * 
	 * @param entity 타겟 개체
	 */
	inline fun rotateTo(entity: Entity) {
		rotateTo(entity.position);
	}

	/**
	 * 특정 위치를 향해 회전한다.
	 * 
	 * @param position 타겟 방향
	 */
	inline fun rotateTo(position: Position) {
		rotateTo(position.x, position.y);
	}

	/**
	 * 특정 좌표를 향해 회전한다.
	 * 
	 * @param x X 좌표
	 * @param y Y 좌표
	 */
	fun rotateTo(x: Float, y: Float) {
		// 샷건 내 360도 구현 참고함
		rotation = toDegrees(atan2(y - this.y.toDouble(), x - this.x.toDouble())).toFloat() - 90f;
	}

	/**
	 * 마우스를 향해 회전한다.
	 */
	fun rotateToCursor() {
		val world = level;
		val projector = world?.projector;
		if(projector == null) return;
		val cameraX = world.cameraX;
		val cameraY = world.cameraY;
		val multiplier = projector.dimensionMultiplier;
		val width = projector.viewportWidth;
		val height = projector.viewportHeight;
		val x = Input.mouseX.toFloat() * multiplier;
		val y = Input.mouseY.toFloat() * multiplier;
		rotation = toDegrees(atan2((height - y) - (this.y - cameraY + height * 0.5f), x - (this.x - cameraX + width * 0.5f)).toDouble()).toFloat() - 90f;
	}

	/**
	 * 개체를 회전한다.
	 * 
	 * @param degrees 회전 각도
	 */
	fun rotate(degrees: Float) {
		if(rotation == degrees) return;
		rotation = degrees;
	}

	/**
	 * 개체의 회전각을 지정한 만큼 증가한다.
	 * 
	 * @param degrees 증가할 각도
	 */
	fun rotateBy(degrees: Float) {
		if(degrees == 0f) return;
		rotation += degrees;
	}

	/**
	 * 지정한 좌표로 순간이동한다. 자바에서는 비효율적이므로 그냥 Entity#position.set를 직접 호출할 것.
	 *
	 * @param x 새 X 좌표
	 * @param y 새 Y 좌표
	 */
	@JvmSynthetic inline fun teleport(x: Float, y: Float) {
		position.set(x, y);
	}

	/**
	 * 지정한 위치로 순간이동한다. 자바에서는 비효율적이므로 그냥 Entity#position.set를 직접 호출할 것.
	 *
	 * @param position 새 위치
	 */
	@JvmSynthetic inline fun teleport(newPosition: Position) {
		position.set(newPosition);
	}

	/**
	 * 매 프레임 호출되어 상태를 갱신한다.
	 *
	 * 상자나 물체처럼 로직이 없는 개체일 수도 있으니 기본은 빈 함수이다.
	 *
	 * @param delta 직전 프레임과의 시간 간격(초). 60fps면 약 0.0167이다. '픽셀/초' 단위의 속도에 delta 를 곱하면 '이번 프레임 이동량'이 된다. (프레임 속도가 달라져도 같은 속도로 움직이게 하려는 공식)
	 */
	override fun update(delta: Float) {}

	/**
	 * 시간이 멈췄어도 isUpdatableWhileFrozen에 관계없이 실행할 로직
	 *
	 * @param delta 직전 프레임과의 시간 간격(초)
	 */
	open fun forceUpdate(delta: Float) {}

	/**
	 * 개체를 월드에서 제거하고 등록을 해제하고 자원도 해제한다.
	 */
	fun remove() {
		world = null;
		dispose();
	}

	override fun toString(): String = "$name$position";

	/**
	 * 이 객체가 갖고 있는 GPU 자원을 정리한다.
	 *   화면이 닫힐 때 한 번 호출된다.
	 */
	override fun dispose() {
		isDisposed = true;
		texture?.let { safeDispose(it) };
	}
}
