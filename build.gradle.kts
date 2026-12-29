import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.JvmDefaultMode

plugins {
	kotlin("jvm") version "2.5.0"
	id("org.jetbrains.dokka-javadoc") version "2.2.0"
}

dependencies {
	api("com.badlogicgames.gdx:gdx:1.14.2")
}

repositories {
	gradlePluginPortal()
}

tasks.withType<JavaCompile>().configureEach {
	// 자바 IDE가 함수를 자동완성할 때 매개변수명 보존
	options.compilerArgs.add("-parameters")

	// package-info.java 한글 깨짐 방지
	options.encoding = "UTF-8"

	// Windows XP 호환성
	sourceCompatibility = "1.8"
	targetCompatibility = "1.8"
}

tasks.withType<KotlinCompile>().configureEach {
	compilerOptions {
		// 자바 IDE가 함수를 자동완성할 때 매개변수명 보존
		javaParameters.set(true)

		// Windows XP 호환성
		jvmTarget.set(JvmTarget.JVM_1_8)
		freeCompilerArgs.add("-Xallow-pre-17-runtime-jdk")

		// 최적화 (-Xstring-concat=indy는 현재 미적용)
		freeCompilerArgs.addAll(listOf("-Xlambdas=indy", "-Xstring-concat=indy", "-Xno-call-assertions", "-Xno-param-assertions", "-Xno-receiver-assertions", "-Xno-source-debug-extension"))
		freeCompilerArgs.addAll(listOf("-Xwarning-level=NOTHING_TO_INLINE:disabled", "-Xwarning-level=UNCHECKED_CAST:disabled"))

		// SinceKotlin 트릭으로 자바 전용 API를 코틀린에서만 숨길 때 나오는 경고 죽이기
		freeCompilerArgs.add("-Xwarning-level=NEWER_VERSION_IN_SINCE_KOTLIN:disabled")

		// 인터페이스 최적화
		jvmDefault = JvmDefaultMode.NO_COMPATIBILITY
	}
}

dokka {
	dokkaSourceSets.configureEach {
		enableJdkDocumentationLink.set(false)
	}

	// 32비트 운영체제에서 2기가 힙 할당으로 실패 방지
	dokkaGeneratorIsolation = ClassLoaderIsolation()
}
