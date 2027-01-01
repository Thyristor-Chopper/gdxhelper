package io.potatogun.gdxhelper.entity.manager;

import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.utils.Array as GdxArray;
import com.badlogic.gdx.utils.IdentityMap;
import com.badlogic.gdx.utils.LongMap;
import com.badlogic.gdx.utils.LongSet;
import com.badlogic.gdx.utils.Pool;

import io.potatogun.gdxhelper.Window;
import io.potatogun.gdxhelper.collections.invoke;
import io.potatogun.gdxhelper.entity.Entity;
import io.potatogun.gdxhelper.pools.ArrayPool;
import io.potatogun.gdxhelper.pools.IdentitySetPool;
import io.potatogun.gdxhelper.pools.LongSetPool;
import io.potatogun.gdxhelper.util.ArraySuppliers;
import io.potatogun.gdxhelper.util.max2;

import kotlin.math.floor;

/**
 * 좌표 분할 격자식 개체 관리자
 *
 * @param    capacity 처음 개체 목록 크기
 * @property tileSize 타일 크기
 */
class SpatialGrid(capacity: Int, private val tileSize: Float) : ArrayEntityManager(capacity) {
	private val entitiesOfTile = LongMap<GdxArray<Entity>>(capacity * 8);
	private val tilesOfEntity = IdentityMap<Entity, LongSet>(capacity);
	private val addQueue = GdxArray<Entity>(false, 8, ArraySuppliers.entity);
	private val removeQueue = GdxArray<Entity>(false, 8, ArraySuppliers.entity);
	private val hashPool = LongSetPool(9);
	private val tileEntityPool = ArrayPool<Entity>(capacity, ordered = false, supplier = ArraySuppliers.entity);
	private val visitedPool = IdentitySetPool<Entity>(capacity / 4);

	override fun add(entity: Entity): Boolean {
		if(entity.isDisposed)
			throw IllegalStateException("entity is disposed");
		if(entity.world?.entities !== this)
			throw IllegalStateException("entity belongs to a different world");
		if(removeQueue.contains(entity, true)) {
			removeQueue.removeValue(entity, true);
			return true;
		}
		if(tilesOfEntity.containsKey(entity) || addQueue.contains(entity, true))
			return false;
		addQueue.add(entity);
		return true;
	}

	override fun remove(entity: Entity): Boolean {
		if(addQueue.contains(entity, true)) {
			addQueue.removeValue(entity, true);
			return true;
		}
		if(!tilesOfEntity.containsKey(entity) || removeQueue.contains(entity, true))
			return false;
		removeQueue.add(entity);
		return true;
	}

	override fun commit() {
		// 제거 큐 처리
		if(removeQueue.size > 0) {
			for(i in 0 until removeQueue.size) {
				val entity = removeQueue(i);
				val hashes = tilesOfEntity.remove(entity);
				if(hashes != null) {
					val iterator = hashes.iterator();
					while(iterator.hasNext) {
						val hash = iterator.next();
						val entities = entitiesOfTile[hash] ?: continue;
						entities.removeValue(entity, true);
						if(entities.size == 0) {
							entitiesOfTile.remove(hash);
							tileEntityPool.free(entities);
						}
					}
					hashPool.free(hashes);
				}
				allEntities.removeValue(entity, true);
			}
			removeQueue.clear();
		}

		// 추가 큐 처리
		if(addQueue.size > 0) {
			for(i in 0 until addQueue.size) {
				val entity = addQueue(i);
				val hashes = hashPool.obtain();
				calculateTileHashes(entity, hashes);

				val iterator = hashes.iterator();
				while(iterator.hasNext) {
					val hash = iterator.next();
					val entities = entitiesOfTile[hash] ?: tileEntityPool.obtain().also { entitiesOfTile.put(hash, it) };
					entities.add(entity);
				}
				tilesOfEntity.put(entity, hashes);
				allEntities.add(entity);
			}
			addQueue.clear();
		}
	}

	override fun updatePosition(entity: Entity) {
		val oldHashes = tilesOfEntity[entity] ?: return;
		val newHashes = hashPool.obtain();
		calculateTileHashes(entity, newHashes);

		// https://github.com/libgdx/libgdx/blob/master/gdx/src/com/badlogic/gdx/utils/LongSet.java
		//   먼저 둘의 크기를 먼저 비교하는 최적화를 하고 원소 내용이 같은지를 비교하기 때문에 안전
		if(oldHashes == newHashes) {
			hashPool.free(newHashes);
			return;
		}

		val oldIterator = oldHashes.iterator();
		while(oldIterator.hasNext) {
			val hash = oldIterator.next();
			if(newHashes.contains(hash)) continue;
			val entities = entitiesOfTile[hash];
			if(entities == null) continue;
			entities.removeValue(entity, true);
			if(entities.size == 0) {
				entitiesOfTile.remove(hash);
				tileEntityPool.free(entities);
			}
		}

		val newIterator = newHashes.iterator();
		while(newIterator.hasNext) {
			val hash = newIterator.next();
			if(oldHashes.contains(hash)) continue;
			val entities = entitiesOfTile[hash] ?: tileEntityPool.obtain().also { entitiesOfTile.put(hash, it) };
			entities.add(entity);
		}

		hashPool.free(oldHashes);
		tilesOfEntity.put(entity, newHashes);
	}

	override fun getNearby(base: Entity, maxDistance: Float): GdxArray<Entity> {
		val output = GdxArray<Entity>(false, allEntities.size, ArraySuppliers.entity);
		getNearby(base, maxDistance, output);
		return output;
	}

	override fun getNearby(base: Entity, maxDistance: Float, output: GdxArray<Entity>) {
		output.clear();

		val outerRange = (maxDistance / tileSize).toInt() + 1;
		val maxHalfLength = max2(base.width, base.height) * 0.5f;

		val entityX = base.x;
		val entityY = base.y;
		val minTileX = floor((entityX - maxHalfLength) / tileSize).toInt() - outerRange;
		val maxTileX = floor((entityX + maxHalfLength) / tileSize).toInt() + outerRange;
		val minTileY = floor((entityY - maxHalfLength) / tileSize).toInt() - outerRange;
		val maxTileY = floor((entityY + maxHalfLength) / tileSize).toInt() + outerRange;

		val visited = visitedPool.obtain();
		for(tileX in minTileX..maxTileX)
			for(tileY in minTileY..maxTileY) {
				val hash = (tileX.toLong() shl 32) or (tileY.toLong() and 0xffffffffL);
				val entities = entitiesOfTile[hash] ?: continue;
				for(i in 0 until entities.size) {
					val entity = entities(i);
					if(entity !== base && visited.add(entity))
						if(base.distanceTo(entity) <= maxDistance)
							output.add(entity);
				}
			}
		visitedPool.free(visited);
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

	private fun calculateTileHashes(entity: Entity, output: LongSet) {
		val maxHalfLength = max2(entity.width, entity.height) * 0.5f;

		val minTileX = floor((entity.x - maxHalfLength) / tileSize).toInt();
		val maxTileX = floor((entity.x + maxHalfLength) / tileSize).toInt();
		val minTileY = floor((entity.y - maxHalfLength) / tileSize).toInt();
		val maxTileY = floor((entity.y + maxHalfLength) / tileSize).toInt();

		output.clear();
		for(tileX in minTileX..maxTileX)
			for(tileY in minTileY..maxTileY) {
				val hash = (tileX.toLong() shl 32) or (tileY.toLong() and 0xffffffffL);
				output.add(hash);
			}
	}
}
