package io.potatogun.gdxhelper.screen;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.graphics.g2d.BitmapFont;

import io.potatogun.gdxhelper.Game;
import io.potatogun.gdxhelper.TaskQueue;
import io.potatogun.gdxhelper.Window;
import io.potatogun.gdxhelper.collections.WeakMutableSet;
import io.potatogun.gdxhelper.util.JavaOnly;
import io.potatogun.gdxhelper.util.getGameInstance;
import io.potatogun.gdxhelper.util.safeRun;
import io.potatogun.gdxhelper.world.World;

/**
 * 월드를 불러오고 월드를 화면에 투영해주는 화면이다.
 *
 * 상속받아서 HUD 등이 포함된 더 확장된 월드 뷰어를 만들 수 있지만
 *   가급적이면 같은 종류의 뷰어는 하나만 생성하는 것을 권한다.
 *
 * @param font 화면 글꼴
 */
open class WorldProjector(font: BitmapFont? = null) : Screen(font) {
	private val game = getGameInstance();
	/**
	 * 현재 보여주고 있는 월드를 반환한다.
	 */
	var projectingWorld: World? = null
		private set;
	/**
	 * 임의의 월드를 투영하고 있는지의 여부
	 */
	val isProjecting: Boolean
		inline get() = (projectingWorld != null);
	private var dimensionMultiplier = 1.0;
	/**
	 * 확대, 축소 비율 (1 = 100%)
	 */
	var zoomLevel: Double
		get() = 1.0 / dimensionMultiplier;
		set(value) {
			dimensionMultiplier = 1.0 / value;
			updateViewport();
			projectingWorld?.updateCamera();
		};
	var viewportWidth = Window.width * dimensionMultiplier.toFloat()
		private set;
	var viewportHeight = Window.height * dimensionMultiplier.toFloat()
		private set;

	@OptIn(JavaOnly::class)
	@SinceKotlin("9999.9")  // 여기서 @JavaOnly를 쓰면 코틀린 내에서 그냥 Screen()를 호출할 때 이 생성자를 호출하려고 시도하면서 에러 남...
	@JvmOverloads
	constructor(settings: Screen.Properties = Screen.Properties()) : this(settings.font);

	init {
		instances.add(this);
	}

	/**
	 * 지정한 월드를 연다.
	 *
	 * @param world           불러올 월드
	 * @param disposePrevious 기존 월드의 자원을 정리할지의 여부
	 * @throws IllegalStateException 다른 뷰어가 해당 월드를 이미 보여주고 있거나 월드의 자원이 이미 해제됐을 때
	 */
	@JvmOverloads open fun loadWorld(world: World, disposePrevious: Boolean = false) {
		if(isProjecting(world)) return;  // 아무 작업도 할 필요 없음
		if(world.isDisposed)
			throw IllegalStateException("world is disposed");
		if(world.projector != null)
			throw IllegalStateException("another projector is already projecting that world");
		val previousWorld: World? = projectingWorld;
		projectingWorld = world;
		world.projector = this;
		world.updateCamera();
		if(previousWorld != null) {
			previousWorld.projector = null;
			if(disposePrevious)
				game.taskQueue.post(previousWorld, safeDisposeWorld);
		}
	}

	/**
	 * 현재 보여주고 있는 월드를 닫는다.
	 *
	 * @param dispose 월드의 자원을 정리할지의 여부
	 * @return 성공 여부
	 */
	@JvmOverloads open fun unloadWorld(dispose: Boolean = false): Boolean {
		val currentWorld: World? = projectingWorld;
		if(currentWorld == null) return false;
		projectingWorld = null;
		currentWorld.projector = null;
		if(dispose)
			game.taskQueue.post(currentWorld, safeDisposeWorld);
		return true;
	}

	/**
	 * 지정한 월드를 투영하고 있는지 확인한다.
	 *
	 * @param world 확인할 월드
	 * @return 투영 중 여부
	 */
	inline fun isProjecting(world: World): Boolean = (projectingWorld === world);

	override fun resize(width: Int, height: Int) {
		super.resize(width, height);
		updateViewport();
		projectingWorld?.updateCamera();
	}

	private inline fun updateViewport() {
		viewportWidth = Window.width * dimensionMultiplier.toFloat();
		viewportHeight = Window.height * dimensionMultiplier.toFloat();
	}

	// 일반적으로 월드가 아닌 뷰어 자체의 배경은 없다(그려봤자 월드의 배경이 반투명하지 않는 이상 월드의 배경에 가려질 것이다).
	override fun drawBackground() {}

	override fun drawContents() {
		// 월드 관련 처리...
		projectingWorld?.let {
			batch.end();  // 월드의 그리기 배치를 처리하기 전에 화면 자체의 배치를 잠시 중지.
			it.render();  // 왜 World#render를 Screen#render가 아닌 drawContents에서 하냐고 묻는다면 월드 뷰어 스크린 입장에서 월드는 이 스크린의 요소 중 하나일 뿐이기 때문이다.
			batch.begin();  // 월드의 그리기가 끝나면 화면의 그리기 배치를 다시 시작
		};
	}

	companion object {
		@JvmField protected val safeDisposeWorld = TaskQueue.Action {
			val world = it as World;
			safeRun<IllegalArgumentException> { world.dispose() };
		};
		// 생성된 모든 인스턴스를 관리하는 목록이다. 생성자에서 자동으로 추가한다. 누가 설마 자바 unsafe의 allocateInstance를 쓰진 않겠지
		private val instances = WeakMutableSet<WorldProjector>();

		/**
		 * 지정한 월드를 보여주고 있는 뷰어를 찾는다.
		 *   그런 뷰어가 없으면 null이다.
		 *
		 * @param world 찾을 대상 월드
		 * @return 찾은 월드 뷰어 (없으면 null)
		 */
		@JvmStatic fun getProjectorByWorld(world: World): WorldProjector? = instances.firstOrNull { it.isProjecting(world) };  // 디컴파일해서 확인한 결과 실제 람다가 생기지는 않고 iterator를 생성해서 인라인으로 직접 찾는다.
	}
}
