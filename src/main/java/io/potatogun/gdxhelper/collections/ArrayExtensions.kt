@file:JvmName("ArrayUtils")
package io.potatogun.gdxhelper.collections;

import com.badlogic.gdx.utils.Array as GdxArray;

import kotlin.random.Random;

inline fun <T> GdxArray<T>.randomOrNull(): T? = if(size == 0) null else this(Random.nextInt(size));

/**
 * 배열에 대한 읽기 전용 뷰를 생성한다.
 *
 * 자바에서는 ArrayUtils.createView(array)로 하면 된다.
 *
 * @return 배열 뷰
 */
inline fun <T> GdxArray<T>.createView(): ArrayView<T> = ArrayView<T>(this);

/**
 * 배열의 모든 원소를 새 배열로 복사한다.(각 원소는 얕은 복사)
 *
 * @return 복사된 배열
 */
fun <T> GdxArray<T>.clone(): GdxArray<T> {
	val output = GdxArray<T>(ordered, size);
	for(i in 0 until size)
		output.add(this(i));
	return output;
}

/**
 * 배열의 모든 원소를 지정한 배열로 복사한다.(각 원소는 얕은 복사)
 *
 * @param output 대상 배열
 */
fun <T> GdxArray<T>.clone(output: GdxArray<T>) {
	output.ensureFullCapacity(size);
	output.clear();
	for(i in 0 until size)
		output.add(this(i));
}

/**
 * 배열의 크기가 지정한 크기보다 작으면 확장한다.
 *
 * 기존 ensureCapacity는 추가로 필요한 용량을 받는데 이 확장함수는 필요한 전체 크기로 판단한다.
 *
 * @param capacity 요구 용량
 */
inline fun <T> GdxArray<T>.ensureFullCapacity(capacity: Int) {
	if(capacity > items.size)  // backing array의 크기가 원하는 크기보다 작을 때만 실행. 디컴파일해서 확인한 결과 getter 메쏘드가 아닌 jvm arraylength 바이트코드를 쓰는 .length 접근으로 바뀐다.
		ensureCapacity(capacity - size);  // ensureCapacity는 backing array의 크기가 아닌 현재 항목의 크기 기준으로 동작.
}

/**
 * ArraySupplier가 없는 배열의 특정 값을 backing array에 직접 접근하는 방식으로 메쏘드 호출 오버헤드 없이 빠르게 접근한다. 배열 바운드 검사도 없다. 자바에서는 인라인화가 안 돼 의미가 없다(Array#get과 오버헤드 차이가 크지 않다).
 *
 * 포트란, 베이직의 배열처럼 arr(5)처럼 사용한다. (사실 get 메쏘드가 이미 있고 확장함수 우선순위가 낮아서 이렇게 만든 거)
 */
@JvmSynthetic inline operator fun <T> GdxArray<T>.invoke(index: Int): T {
	// 설명: 자바의 '(T) ((Object[]) array.items)[i]'와 같은 동작을 해서 ClassCastException을 회피한다.
	//   단 자바는 jdk 1.5 미만과의 호환을 위해 타입을 소거하므로 이미 $this$invoke(이 배열 객체)의 items는 컴파일 이후 이미 Object[]이므로 디컴파일해서 확인하면 Object[]로 캐스팅하는 부분은 빠져 있으나
	//   실제 게임 코드에서 array supplier가 없는 배열에 대한 (T) array.items[i] (컴파일 시 암묵적으로 '((T[]) array.items)[i]'가 돼서 예외가 남)과는 다르게 여기서는 자료형이 소거된 상태로 처리되므로 오류가 나지 않는다.
	@Suppress("PLATFORM_CLASS_MAPPED_TO_KOTLIN")
	return (this.items as Array<Object>? as Array<Object>)[index] as T;  // 그냥 'this.items as Array<Object>'라고만 하면 이 미친 컴파일러가 Intrinsics.checkNotNull를 삽입해서
}

/**
 * ArraySupplier가 없는 2차원 배열의 특정 값을 backing array에 직접 접근하는 방식으로 메쏘드 호출 오버헤드 없이 빠르게 접근한다. 배열 바운드 검사도 없다. 자바에서는 인라인화가 안 돼 의미가 없다(Array#get과 오버헤드 차이가 크지 않다).
 *
 * 포트란, 베이직의 배열처럼 arr(452, 455)처럼 사용한다.
 */
@JvmSynthetic inline operator fun <T> GdxArray<GdxArray<T>>.invoke(i: Int, j: Int): T {
	return this(i)(j);
}
