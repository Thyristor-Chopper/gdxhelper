package io.potatogun.gdxhelper.entity.manager;

import com.badlogic.gdx.utils.Array as GdxArray;

import io.potatogun.gdxhelper.collections.invoke;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.util.ArraySuppliers;

import java.util.function.Consumer;

/**
 * 선형 목록에서 모두 관리하는 기초적인 개체 관리자이자 reference implementation 역할을 한다.
 *
 * @param    capacity        처음 개체 목록 크기
 * @property nearbyThreshold getNearby에서 사용할 가깝다의 기준
 * @param    ordered         개체 등록 순서 보장 여부
 */
open class LinearManager @JvmOverloads constructor(capacity: Int, @JvmField protected val nearbyThreshold: Float, ordered: Boolean = false) : ArrayEntityManager(capacity, ordered) {
	private val addQueue = GdxArray<Entity>(false, 8, ArraySuppliers.entity);
	private val removeQueue = GdxArray<Entity>(false, 8, ArraySuppliers.entity);

	override fun add(entity: Entity): Boolean {
		if(entity.isDisposed)
			throw IllegalStateException("entity is disposed");
		if(entity.world?.entities !== this)
			throw IllegalStateException("entity belongs to a different world");
		if(removeQueue.contains(entity, true)) {
			removeQueue.removeValue(entity, true);
			return true;
		}
		if(allEntities.contains(entity, true) || addQueue.contains(entity, true))
			return false;
		addQueue.add(entity);
		return true;
	}

	override fun remove(entity: Entity): Boolean {
		if(addQueue.contains(entity, true)) {
			addQueue.removeValue(entity, true);
			return true;
		}
		if(!allEntities.contains(entity, true) || removeQueue.contains(entity, true))
			return false;
		removeQueue.add(entity);
		return true;
	}

	override fun commit() {
		// 제거 큐 처리
		if(removeQueue.size > 0) {
			for(i in 0 until removeQueue.size) {
				val entity = removeQueue(i);
				allEntities.removeValue(entity, true);
			}
			removeQueue.clear();
		}

		// 추가 큐 처리
		if(addQueue.size > 0) {
			for(i in 0 until addQueue.size) {
				val entity = addQueue(i);
				allEntities.add(entity);
			}
			addQueue.clear();
		}
	}

	override fun getNearby(base: Entity): GdxArray<Entity> {
		val output = GdxArray<Entity>(false, allEntities.size, ArraySuppliers.entity);
		getNearby(base, output);
		return output;
	}

	override fun getNearby(base: Entity, output: GdxArray<Entity>) {
		output.clear();
		for(i in 0 until allEntities.size) {
			val entity = allEntities(i);
			if(entity !== base && entity.distanceTo(base) <= nearbyThreshold)
				output.add(entity);
		}
	}

	override fun dispose() {
		super.dispose();

		// Entity#setWorld를 했는데 새 월드를 한 번도 연 적이 없어서 update가 되지 않아 실제로는 추가되지 않고 고립되는 상황 방지
		if(addQueue.size > 0)
			for(i in 0 until addQueue.size) {
				val entity = addQueue(i);
				entity.dispose();
			}
	}
}
