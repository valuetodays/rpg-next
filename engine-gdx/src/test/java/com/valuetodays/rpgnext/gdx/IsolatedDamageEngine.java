package com.valuetodays.rpgnext.gdx;

import com.valuetodays.rpgnext.core.battle.BattleEngine;
import com.valuetodays.rpgnext.core.battle.BattlePhase;
import com.valuetodays.rpgnext.core.content.BattleCommandSelection;
import java.io.IOException;
import java.lang.reflect.RecordComponent;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.ToIntFunction;
import javax.tools.ToolProvider;

/** Compile only a temporary BattleEngine. Selection and simulation reuse their exact test/runtime bytecode. */
final class IsolatedDamageEngine extends URLClassLoader {
    private static final ClassLoader HOST = BattleSimulation.class.getClassLoader();
    private static final List<String> LOCAL = List.of(BattleEngine.class.getName(), BattlePhase.class.getName(),
        BattleSimulation.class.getName(), BattleCommandSelection.class.getName());

    private static boolean local(String name) {
        return LOCAL.stream().anyMatch(root -> name.equals(root) || name.startsWith(root + "$"));
    }

    private static URL location(Class<?> type) {
        return type.getProtectionDomain().getCodeSource().getLocation();
    }

    IsolatedDamageEngine(Path dir) throws Exception {
        super(new URL[]{compile(dir), location(BattleSimulation.class), location(BattleEngine.class)}, HOST);
    }

    @Override protected Class<?> loadClass(String name, boolean resolve) throws ClassNotFoundException {
        if (!local(name)) {
            return super.loadClass(name, resolve);
        }
        synchronized (getClassLoadingLock(name)) {
            var type = findLoadedClass(name);
            if (type == null) {
                type = findClass(name);
            }
            if (resolve) {
                resolveClass(type);
            }
            return type;
        }
    }

    private static URL compile(Path dir) throws Exception {
        var compiler = ToolProvider.getSystemJavaCompiler();
        if (compiler == null) {
            throw new IllegalStateException("F21 requires the test JDK compiler");
        }
        String source;
        try (var input = IsolatedDamageEngine.class.getResourceAsStream("/damage-contract/BattleEngine.java")) {
            source = new String(java.util.Objects.requireNonNull(input).readAllBytes(),
                java.nio.charset.StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
        String original = """
                    private int damage(Actor a, Actor target, int power) {
                        long raw = Math.max(1L, (long) a.effective().attack() + power - target.effective().defense());
                        if (target.defending) {
                            raw = Math.max(1, raw / 2);
                        }
                        int damage = (int) Math.min(target.hp, raw);
                """;
        String replacement = """
                    public static java.util.function.ToIntFunction<int[]> research;
                    private int damage(Actor a, Actor target, int power) {
                        int damage = research.applyAsInt(new int[]{a.effective().attack(), power,
                            target.effective().defense(), target.hp, target.defending ? 1 : 0});
                """;
        if (!source.contains(original) || source.indexOf(original) != source.lastIndexOf(original)) {
            throw new IllegalStateException("Review changed BattleEngine.damage before running F21");
        }
        var path = Files.writeString(dir.resolve("BattleEngine.java"), source.replace(original, replacement));
        int exit = compiler.run(null, null, null, "-proc:none", "-encoding", "UTF-8", "--release", "25",
            "-classpath", Path.of(location(BattleEngine.class).toURI()).toString(),
            "-d", dir.toString(), path.toString());
        if (exit != 0) {
            throw new IOException("Temporary battle compilation failed: " + exit);
        }
        return dir.toUri().toURL();
    }

    // Reconstruct only the isolated records and enums. Shared immutable definitions retain their identity.
    private static Object copy(Object value, ClassLoader to) throws ReflectiveOperationException {
        if (value instanceof List<?> list) {
            var result = new ArrayList<>();
            for (var item : list) {
                result.add(copy(item, to));
            }
            return List.copyOf(result);
        }
        if (value instanceof Set<?> set) {
            var result = new HashSet<>();
            for (var item : set) {
                result.add(copy(item, to));
            }
            return Set.copyOf(result);
        }
        if (value instanceof Map<?, ?> map) {
            var result = new HashMap<>();
            for (var entry : map.entrySet()) {
                result.put(copy(entry.getKey(), to), copy(entry.getValue(), to));
            }
            return Map.copyOf(result);
        }
        if (value == null || !local(value.getClass().getName())) {
            return value;
        }
        var target = to.loadClass(value.getClass().getName());
        if (value instanceof Enum<?> key) {
            var constant = target.getField(key.name());
            constant.setAccessible(true);
            return constant.get(null);
        }
        var parts = value.getClass().getRecordComponents();
        var args = new Object[parts.length];
        for (int i = 0; i < parts.length; i++) {
            var read = parts[i].getAccessor();
            read.setAccessible(true);
            args[i] = copy(read.invoke(value), to);
        }
        var ctor = target.getDeclaredConstructor(Arrays.stream(target.getRecordComponents())
            .map(RecordComponent::getType).toArray(Class<?>[]::new));
        ctor.setAccessible(true);
        return ctor.newInstance(args);
    }

    BattleSimulation.Report run(BattleSimulation.Scenario scenario, BattleSimulation.Policy policy,
                                long seed, int limit, ToIntFunction<int[]> formula) throws Exception {
        var engine = loadClass(BattleEngine.class.getName());
        var field = engine.getField("research");
        var input = copy(scenario, this);
        var strategy = copy(policy, this);
        var run = loadClass(BattleSimulation.class.getName()).getDeclaredMethod("run",
            input.getClass(), strategy.getClass(), long.class, int.class);
        run.setAccessible(true);
        field.set(null, formula);
        try {
            var report = run.invoke(null, input, strategy, seed, limit);
            return (BattleSimulation.Report) copy(report, HOST);
        } finally {
            field.set(null, null);
        }
    }
}
