package ru.itmo;

import javax.lang.model.element.Modifier;
import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import java.lang.reflect.Parameter;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;

import com.palantir.javapoet.JavaFile;
import com.palantir.javapoet.MethodSpec;
import com.palantir.javapoet.TypeName;
import com.palantir.javapoet.TypeSpec;

public record Implementor(String outputDirectory) {

	/**
	 * Имплементор по данной папке с class файлами java ищет в ней java класс,
	 * которые требуется реализовать.
	 * Класс записывает реализацию в папку `outputDirectory` (учитывая пакеты)
	 * и возвращает полное название нового класса.
	 * Реализация должна находится в том же пакете, что и исходный класс/интерфейс.
	 * <p>
	 * Например, требуется реализовать интерфейс `ru.itmo.AnInterface`.
	 * Тогда в папке directoryPath ожидается файл ru/itmo/AnInterface.class.
	 * Implementor генерирует реализацию этого интерфейса, кладет её в
	 * <outputDirectory>/ru/itmo/AnInterfaceImpl.java
	 * и возвращает полное имя сгенерированного класса ru.itmo.AnInterfaceImpl.
	 *
	 * @param directoryPath путь до директории, которая содержит данный
	 *                      класс/интерфейс
	 * @param className     полное название класса/интерфейса, которое требуется
	 *                      реализовать
	 * @throws ImplementorException в тех ситуациях когда
	 *                              1) Невозможно создать наследника класса.
	 *                              2) Входной класс не найден.
	 *                              3) Невозможно записать сгенерированный класс.
	 */
	public String implementFromDirectory(String directoryPath, String className) throws ImplementorException {

		Class<?> clazz;
		try {
			URL url = Path.of(directoryPath).toUri().toURL();
			try (URLClassLoader loader = new URLClassLoader(new URL[] { url },
					Thread.currentThread().getContextClassLoader())) {
				clazz = loader.loadClass(className);
			}
		} catch (Exception e) {
			throw new ImplementorException("Cannot load class: " + className, e);
		}

		String packageName = clazz.getPackageName();
		return generateImpl(clazz, packageName);
	}

	/**
	 * Имплементор ищет java класс/интерфейс из стандартной библиотеки, которые
	 * требуется реализовать.
	 * Класс записывает реализацию в папку `outputDirectory`.
	 * Реализация должна находится в default пакете.
	 * <p>
	 * Например, требуется реализовать интерфейс `java.lang.Comparable`
	 * Имплементор генерирует реализацию этого интерфейса, кладет её в
	 * `outputDirectory/ComparableImpl.java и
	 * возвращает полное имя сгенерированного класса ComparableImpl.
	 *
	 * @param className полное название класса/интерфейса, которое требуется
	 *                  реализовать
	 * @return полное название нового класса, например ComparableImpl
	 * @throws ImplementorException в тех ситуациях когда
	 *                              1) Невозможно создать наследника класса.
	 *                              2) Входной класс не найден.
	 *                              3) Невозможно записать сгенерированный класс.
	 */
	public String implementFromStandardLibrary(String className) throws ImplementorException {

		Class<?> clazz;
		try {
			clazz = Class.forName(className);
		} catch (Exception e) {
			throw new ImplementorException("Cannot load class: " + className, e);
		}

		return generateImpl(clazz, "");
	}

	private String generateImpl(Class<?> clazz, String targetPackage) throws ImplementorException {

		if (!clazz.isInterface() && !java.lang.reflect.Modifier.isAbstract(clazz.getModifiers())) {
			throw new ImplementorException(clazz.getName() + "is not interface or abstract class");
		}
		if (java.lang.reflect.Modifier.isFinal(clazz.getModifiers())) {
			throw new ImplementorException("Cannot extend final class: " + clazz.getName());
		}

		String implName = clazz.getName()
				.substring(clazz.getPackageName().isEmpty() ? 0 : clazz.getPackageName().length() + 1)
				.replace('.', '$') + "Impl";

		TypeSpec.Builder classBuilder = TypeSpec.classBuilder(implName).addModifiers(Modifier.PUBLIC);

		if (clazz.isInterface()) {
			classBuilder.addSuperinterface(clazz);
		} else {
			classBuilder.superclass(clazz);
			addConstructors(clazz, classBuilder);
		}

		addMethods(clazz, classBuilder);

		JavaFile javaFile = JavaFile.builder(targetPackage, classBuilder.build())
				.indent("    ")
				.build();

		try {
			javaFile.writeTo(Paths.get(outputDirectory));
		} catch (Exception e) {
			throw new ImplementorException("Cannot write generated file", e);
		}

		return targetPackage.isEmpty() ? implName : targetPackage + "." + implName;

	}

	private void addConstructors(Class<?> clazz, TypeSpec.Builder classBuilder) throws ImplementorException {

		List<Constructor<?>> accessible = Arrays.stream(clazz.getDeclaredConstructors())
				.filter(c -> !java.lang.reflect.Modifier.isPrivate(c.getModifiers()))
				.toList();

		if (accessible.isEmpty()) {
			throw new ImplementorException("No accessibly constructors in " + clazz.getName());
		}

		for (Constructor<?> constructor : accessible) {
			classBuilder.addMethod(buildConstructor(constructor));
		}
	}

	private MethodSpec buildConstructor(Constructor<?> constructor) {
		MethodSpec.Builder builder = MethodSpec.constructorBuilder()
				.addModifiers(Modifier.PUBLIC);

		Parameter[] parameters = constructor.getParameters();
		List<String> paramNames = new ArrayList<>();

		for (int i = 0; i < parameters.length; i++) {
			String name = "arg" + i;
			builder.addParameter(TypeName.get(parameters[i].getType()), name);
			paramNames.add(name);
		}
		for (Class<?> ex : constructor.getExceptionTypes()) {
			builder.addException(ex);
		}

		if (paramNames.isEmpty()) {
			builder.addStatement("super()");
		} else {
			builder.addStatement("super(" + String.join(", ", paramNames) + ")");
		}

		return builder.build();
	}

	private void addMethods(Class<?> clazz, TypeSpec.Builder classBuilder) {
		Map<String, Method> seen = new LinkedHashMap<>();

		for (Method method : clazz.getMethods()) {
			if (java.lang.reflect.Modifier.isAbstract(method.getModifiers())) {
				seen.putIfAbsent(methodSignature(method), method);
			}
		}

		for (Method method : seen.values()) {
			classBuilder.addMethod(buildMethod(method));
		}
	}

	private MethodSpec buildMethod(Method method) {
		MethodSpec.Builder builder = MethodSpec.methodBuilder(method.getName())
				.addAnnotation(Override.class)
				.addModifiers(Modifier.PUBLIC)
				.returns(TypeName.get(method.getReturnType()));

		Parameter[] parameters = method.getParameters();
		for (int i = 0; i < parameters.length; i++) {
			builder.addParameter(TypeName.get(parameters[i].getType()), "arg" + i);
		}

		for (Class<?> ex : method.getExceptionTypes()) {
			builder.addException(ex);
		}

		addDefaultReturn(builder, method.getReturnType());

		return builder.build();
	}

	private void addDefaultReturn(MethodSpec.Builder builder, Class<?> returnType) {
		if (returnType == void.class) {
			// пустое тело
		} else if (returnType == boolean.class) {
			builder.addStatement("return false");
		} else if (returnType.isPrimitive()) {
			builder.addStatement("return 0");
		} else {
			builder.addStatement("return null");
		}
	}

	private String methodSignature(Method method) {
		StringBuilder sb = new StringBuilder(method.getName()).append("(");
		Class<?>[] params = method.getParameterTypes();
		for (int i = 0; i < params.length; i++) {
			if (i > 0)
				sb.append(",");
			sb.append(params[i].getName());
		}
		return sb.append(")").toString();
	}

}
