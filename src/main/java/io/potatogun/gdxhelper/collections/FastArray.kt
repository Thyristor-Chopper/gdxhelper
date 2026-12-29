package io.potatogun.gdxhelper.collections;

import com.badlogic.gdx.utils.Array as GdxArray;
import com.badlogic.gdx.utils.ArraySupplier;
import com.badlogic.gdx.utils.IdentitySet;
import com.badlogic.gdx.utils.ObjectSet;

class FastArray<T> : GdxArray<T> {
	// private val objectSet = ObjectSet<T>(capacity);
	// private val identitySet = IdentitySet<T>(capacity);

	constructor(capacity: Int) : super(true, capacity, ArraySupplier.ANY as ArraySupplier<Array<T>>);

	constructor(ordered: Boolean, capacity: Int) : super(ordered, capacity, ArraySupplier.ANY as ArraySupplier<Array<T>>);

	constructor(ordered: Boolean, capacity: Int, supplier: ArraySupplier<Array<T>>) : super(ordered, capacity, supplier);

	// TODO: add, remove 시 집합과 동기화

	/*
	override fun contains(value: T, identity: Boolean) {
		if(value == null || identity)
			return identitySet.contains(value);
		else
			return objectSet.contains(value);
	}
	*/
}
