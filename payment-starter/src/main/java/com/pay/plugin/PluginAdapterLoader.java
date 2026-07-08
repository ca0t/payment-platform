package com.pay.plugin;

import com.pay.adapter.ChannelRegistry;
import com.pay.adapter.PaymentChannelAdapter;
import com.pay.config.PaymentProperties;
import com.pay.domain.entity.PlatformChannelAdapterDO;
import com.pay.domain.entity.PlatformPluginScanHistoryDO;
import com.pay.domain.enums.status.ChannelAdapterStatus;
import com.pay.domain.enums.status.PluginScanStatus;
import com.pay.domain.enums.type.ChannelAdapterSourceType;
import com.pay.service.PlatformPluginScanHistoryService;
import lombok.RequiredArgsConstructor;
import lombok.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.config.AutowireCapableBeanFactory;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.TimeUnit;
import java.util.jar.Attributes;
import java.util.jar.JarFile;
import java.util.jar.Manifest;
import java.util.stream.Collectors;
import java.util.stream.Stream;

/**
 * 外部适配器插件加载器。
 *
 * <p>职责：</p>
 * - 扫描插件目录中的 jar 并通过 Java SPI 装载 {@code PaymentChannelAdapter}
 * - 支持传统单 jar 插件与“主 jar + lib 依赖 jar”的目录化插件包
 * - 运行时卸载/重新加载指定适配器
 * - 使用插件包指纹（size/mtime/SHA-256）判断是否需要热更新
 */
@Slf4j
@Component
@RequiredArgsConstructor
public class PluginAdapterLoader {

    private static final String SERVICE_RESOURCE = "META-INF/services/com.pay.adapter.PaymentChannelAdapter";
    private static final String JAR_SUFFIX = ".jar";

    private final PaymentProperties paymentProperties;
    private final ChannelRegistry channelRegistry;
    private final AutowireCapableBeanFactory beanFactory;
    private final PlatformAdapter platformAdapter;
    private final PlatformPluginScanHistoryService platformPluginScanHistoryService;

    /**
     * pluginKeyPath -> 运行时上下文。
     */
    private final ConcurrentHashMap<String, PluginJarRuntime> pluginRuntimeMap = new ConcurrentHashMap<>();

    /**
     * adapterType -> pluginKeyPath。
     */
    private final ConcurrentHashMap<String, String> adapterJarPathMap = new ConcurrentHashMap<>();

    @EventListener(ApplicationReadyEvent.class)
    public void loadOnStartup() {
        PluginScanResult result = scanPlugins();
        if (!result.isEnabled()) {
            return;
        }
        if (paymentProperties.getPlugin().isFailFast()
                && result.getLoadedAdapterCount() == 0
                && result.getScannedJarCount() > 0) {
            throw new IllegalStateException(result.getMessage());
        }
    }

    public synchronized PluginScanResult scanPlugins() {
        PaymentProperties.Plugin plugin = paymentProperties.getPlugin();
        Path pluginDir = resolvePluginDir(plugin.getDir());
        LocalDateTime scanTime = LocalDateTime.now();
        long startNano = System.nanoTime();
        String scanBatchNo = "PSH" + System.currentTimeMillis();
        if (!plugin.isEnabled()) {
            return PluginScanResult.builder()
                    .enabled(false)
                    .scanBatchNo(scanBatchNo)
                    .pluginDir(pluginDir.toAbsolutePath().toString())
                    .message("插件目录扫描已关闭")
                    .status(PluginScanStatus.DISABLED)
                    .durationMs(0)
                    .build();
        }

        try {
            Files.createDirectories(pluginDir);
            List<PluginArchive> pluginArchives = discoverPluginArchives(pluginDir);
            Set<String> currentPluginPaths = pluginArchives.stream()
                    .map(PluginArchive::getKeyPath)
                    .collect(Collectors.toSet());

            int loadedAdapterCount = 0;
            int skippedJarCount = 0;
            int failedJarCount = 0;
            List<PlatformChannelAdapterDO> scannedAdapters = new ArrayList<>();
            List<String> detailLines = new ArrayList<>();

            detailLines.addAll(unloadRemovedJars(currentPluginPaths));

            for (PluginArchive pluginArchive : pluginArchives) {
                String pluginPath = pluginArchive.getKeyPath();
                try {
                    JarFingerprint currentFingerprint = buildJarFingerprint(pluginArchive.getClasspathJars());
                    PluginJarRuntime runtime = pluginRuntimeMap.get(pluginPath);
                    PluginLoadOutcome outcome;
                    if (runtime != null && runtime.getFingerprint().sameAs(currentFingerprint)) {
                        skippedJarCount++;
                        detailLines.add("SKIPPED | " + pluginArchive.getDisplayName() + " | 指纹=" + currentFingerprint.getSha256()
                                + " | 已加载缓存命中，插件包未变化");
                        scannedAdapters.addAll(copyCachedRecords(runtime.getLoadedAdapters(), scanTime));
                        continue;
                    }
                    if (runtime != null) {
                        outcome = reloadPluginJar(pluginArchive, scanTime, false, "扫描检测到插件文件变化，已自动热更新");
                    } else {
                        outcome = loadPluginJar(pluginArchive, scanTime, false);
                    }
                    detailLines.addAll(outcome.getDetailLines());
                    loadedAdapterCount += outcome.getLoadedAdapters().size();
                    if (outcome.isSkippedJar()) {
                        skippedJarCount++;
                    }
                    scannedAdapters.addAll(outcome.getLoadedAdapters());
                } catch (Exception ex) {
                    failedJarCount++;
                    detailLines.add("FAILED | " + pluginArchive.getDisplayName() + " | " + firstLine(ex.getMessage()));
                    log.error("[platform] 插件包处理失败: plugin={}, reason={}", pluginArchive.getKeyPath(), ex.getMessage(), ex);
                }
            }

            platformAdapter.upsertPluginAdapters(scannedAdapters, scanTime);
            platformAdapter.markMissingPluginAdapters(
                    scannedAdapters.stream().map(PlatformChannelAdapterDO::getAdapterType).collect(Collectors.toSet()),
                    scanTime
            );

            int durationMs = toDurationMs(startNano);
            PluginScanStatus status = failedJarCount > 0
                    ? (loadedAdapterCount > 0 || skippedJarCount > 0 ? PluginScanStatus.PARTIAL : PluginScanStatus.FAILED)
                    : PluginScanStatus.SUCCESS;
            String detailLog = String.join("\n", detailLines);
            String message = String.format("插件扫描完成：目录=%s，插件包=%d，新增/更新适配器=%d，跳过=%d，失败=%d",
                    pluginDir.toAbsolutePath(), pluginArchives.size(), loadedAdapterCount, skippedJarCount, failedJarCount);
            recordHistory(scanBatchNo, pluginDir, pluginArchives.size(), loadedAdapterCount, skippedJarCount, failedJarCount,
                    status, message, detailLog, durationMs, scanTime);
            log.info("[platform] {}", message);
            return PluginScanResult.builder()
                    .enabled(true)
                    .scanBatchNo(scanBatchNo)
                    .pluginDir(pluginDir.toAbsolutePath().toString())
                    .scannedJarCount(pluginArchives.size())
                    .loadedAdapterCount(loadedAdapterCount)
                    .skippedJarCount(skippedJarCount)
                    .failedJarCount(failedJarCount)
                    .message(message)
                    .detailLog(detailLog)
                    .status(status)
                    .durationMs(durationMs)
                    .build();
        } catch (Exception e) {
            int durationMs = toDurationMs(startNano);
            String message = String.format("插件扫描失败：dir=%s, reason=%s", pluginDir.toAbsolutePath(), e.getMessage());
            String detailLog = "FAILED | " + pluginDir.toAbsolutePath() + " | " + firstLine(e.getMessage());
            recordHistory(scanBatchNo, pluginDir, 0, 0, 0, 1,
                    PluginScanStatus.FAILED, message, detailLog, durationMs, scanTime);
            log.error("[platform] {}", message, e);
            if (plugin.isFailFast()) {
                throw new IllegalStateException(message, e);
            }
            return PluginScanResult.builder()
                    .enabled(true)
                    .scanBatchNo(scanBatchNo)
                    .pluginDir(pluginDir.toAbsolutePath().toString())
                    .message(message)
                    .detailLog(detailLog)
                    .status(PluginScanStatus.FAILED)
                    .durationMs(durationMs)
                    .build();
        }
    }

    public synchronized PluginUnloadResult unloadPlugin(String adapterType) {
        PlatformChannelAdapterDO adapter = platformAdapter.findByAdapterType(adapterType)
                .orElseThrow(() -> new IllegalArgumentException("插件适配器不存在: " + adapterType));
        if (adapter.getSourceType() != ChannelAdapterSourceType.PLUGIN) {
            throw new IllegalArgumentException("仅支持卸载来源为 PLUGIN 的适配器: " + adapterType);
        }
        if (platformAdapter.hasEnabledChannelConfig(adapterType)) {
            throw new IllegalStateException("存在启用中的通道仍在使用该适配器，请先停用相关通道: " + adapterType);
        }

        String pluginPath = findJarPath(adapterType, adapter);
        PluginJarRuntime runtime = pluginRuntimeMap.get(pluginPath);
        if (runtime != null) {
            List<PlatformChannelAdapterDO> remaining = runtime.getLoadedAdapters().stream()
                    .filter(item -> !Objects.equals(item.getAdapterType(), adapterType))
                    .collect(Collectors.toList());
            channelRegistry.unregisterAdapterType(adapterType);
            adapterJarPathMap.remove(adapterType);
            if (remaining.isEmpty()) {
                pluginRuntimeMap.remove(pluginPath);
                closeQuietly(runtime.getClassLoader());
            } else {
                pluginRuntimeMap.put(pluginPath, new PluginJarRuntime(runtime.getFingerprint(), runtime.getClassLoader(), deepCopy(remaining)));
            }
        }

        String message = "已手动卸载，后续自动扫描不会恢复；可通过“重新加载/热更新”按钮恢复";
        platformAdapter.markPluginUnloaded(adapterType, LocalDateTime.now(), message);
        return PluginUnloadResult.builder()
                .adapterType(adapterType)
                .jarFileName(adapter.getJarFileName())
                .message(message)
                .success(true)
                .build();
    }

    public synchronized PluginReloadResult reloadPlugin(String adapterType) {
        PlatformChannelAdapterDO adapter = platformAdapter.findByAdapterType(adapterType)
                .orElseThrow(() -> new IllegalArgumentException("插件适配器不存在: " + adapterType));
        if (adapter.getSourceType() != ChannelAdapterSourceType.PLUGIN) {
            throw new IllegalArgumentException("仅支持重新加载来源为 PLUGIN 的适配器: " + adapterType);
        }
        String pluginPath = findJarPath(adapterType, adapter);
        Path pluginFile = Paths.get(pluginPath);
        if (!Files.exists(pluginFile)) {
            throw new IllegalStateException("插件包不存在，无法重新加载: " + pluginPath);
        }

        PluginArchive pluginArchive;
        try {
            pluginArchive = resolvePluginArchive(pluginFile);
        } catch (IOException e) {
            throw new IllegalStateException("解析插件包失败: " + firstLine(e.getMessage()), e);
        }

        LocalDateTime operateTime = LocalDateTime.now();
        boolean hotUpdated = pluginRuntimeMap.containsKey(pluginPath);
        PluginLoadOutcome outcome;
        try {
            outcome = hotUpdated
                    ? reloadPluginJar(pluginArchive, operateTime, true, "插件已重新加载，若 jar 已替换则已完成热更新")
                    : loadPluginJar(pluginArchive, operateTime, true);
        } catch (Exception e) {
            throw new IllegalStateException("插件重新加载失败: " + firstLine(e.getMessage()), e);
        }
        platformAdapter.upsertPluginAdapters(outcome.getLoadedAdapters(), operateTime);
        return PluginReloadResult.builder()
                .adapterType(adapterType)
                .jarFileName(pluginArchive.getDisplayName())
                .jarFingerprint(firstFingerprint(outcome.getLoadedAdapters()))
                .loadedAdapterCount(outcome.getLoadedAdapters().size())
                .hotUpdated(hotUpdated)
                .message(outcome.getMessage())
                .success(true)
                .build();
    }

    private PluginLoadOutcome loadPluginJar(PluginArchive pluginArchive, LocalDateTime scanTime, boolean forceLoadUnloaded) throws Exception {
        PreparedPluginJar prepared = preparePluginJar(pluginArchive, scanTime, forceLoadUnloaded);
        if (prepared.getAdapterRecords().isEmpty()) {
            closeQuietly(prepared.getClassLoader());
            String message = prepared.getDetailLines().isEmpty()
                    ? "插件未装载任何适配器"
                    : prepared.getDetailLines().get(prepared.getDetailLines().size() - 1);
            return new PluginLoadOutcome(Collections.emptyList(), prepared.getDetailLines(), message, true);
        }

        for (PreparedAdapter candidate : prepared.getAdapters()) {
            if (channelRegistry.containsAdapterType(candidate.getAdapter().adapterType())) {
                closeQuietly(prepared.getClassLoader());
                throw new IllegalStateException("适配器类型已存在，禁止重复加载: " + candidate.getAdapter().adapterType());
            }
        }

        for (PreparedAdapter candidate : prepared.getAdapters()) {
            channelRegistry.register(candidate.getAdapter());
            adapterJarPathMap.put(candidate.getAdapter().adapterType(), prepared.getJarPath());
            log.info("[platform] 插件适配器加载成功: adapterType={}, class={}, plugin={}",
                    candidate.getAdapter().adapterType(), candidate.getClassName(), prepared.getJarPath());
        }
        List<PlatformChannelAdapterDO> loadedAdapters = deepCopy(prepared.getAdapterRecords());
        pluginRuntimeMap.put(prepared.getJarPath(), new PluginJarRuntime(prepared.getFingerprint(), prepared.getClassLoader(), loadedAdapters));

        List<String> detailLines = new ArrayList<>(prepared.getDetailLines());
        detailLines.add("LOADED | " + prepared.getDisplayName() + " | 指纹=" + prepared.getFingerprint().getSha256() + " | adapter="
                + loadedAdapters.stream().map(PlatformChannelAdapterDO::getAdapterType).collect(Collectors.joining(",")));
        String message = String.format("插件加载成功：plugin=%s，adapter=%s",
                prepared.getDisplayName(),
                loadedAdapters.stream().map(PlatformChannelAdapterDO::getAdapterType).collect(Collectors.joining(",")));
        return new PluginLoadOutcome(loadedAdapters, detailLines, message, false);
    }

    private PluginLoadOutcome reloadPluginJar(PluginArchive pluginArchive,
                                              LocalDateTime scanTime,
                                              boolean forceLoadUnloaded,
                                              String successMessage) throws Exception {
        String pluginPath = pluginArchive.getKeyPath();
        PluginJarRuntime oldRuntime = pluginRuntimeMap.get(pluginPath);
        if (oldRuntime == null) {
            return loadPluginJar(pluginArchive, scanTime, forceLoadUnloaded);
        }

        PreparedPluginJar prepared = preparePluginJar(pluginArchive, scanTime, forceLoadUnloaded);
        if (prepared.getAdapterRecords().isEmpty()) {
            closeQuietly(prepared.getClassLoader());
            throw new IllegalStateException("重新加载失败，新的插件内容未提供任何可用适配器: " + prepared.getDisplayName());
        }

        Set<String> oldAdapterTypes = oldRuntime.getLoadedAdapters().stream()
                .map(PlatformChannelAdapterDO::getAdapterType)
                .collect(Collectors.toSet());
        Set<String> newAdapterTypes = prepared.getAdapterRecords().stream()
                .map(PlatformChannelAdapterDO::getAdapterType)
                .collect(Collectors.toSet());
        for (PreparedAdapter candidate : prepared.getAdapters()) {
            String currentAdapterType = candidate.getAdapter().adapterType();
            if (channelRegistry.containsAdapterType(currentAdapterType) && !oldAdapterTypes.contains(currentAdapterType)) {
                closeQuietly(prepared.getClassLoader());
                throw new IllegalStateException("热更新失败，适配器类型与其他插件冲突: " + currentAdapterType);
            }
        }

        Set<String> removedAdapterTypes = new HashSet<>(oldAdapterTypes);
        removedAdapterTypes.removeAll(newAdapterTypes);
        for (String removedAdapterType : removedAdapterTypes) {
            if (platformAdapter.hasEnabledChannelConfig(removedAdapterType)) {
                closeQuietly(prepared.getClassLoader());
                throw new IllegalStateException("热更新失败，新插件版本不再提供适配器且仍有启用通道使用: " + removedAdapterType);
            }
        }

        for (PreparedAdapter candidate : prepared.getAdapters()) {
            channelRegistry.register(candidate.getAdapter());
            adapterJarPathMap.put(candidate.getAdapter().adapterType(), pluginPath);
            log.info("[platform] 插件适配器热更新成功: adapterType={}, class={}, plugin={}",
                    candidate.getAdapter().adapterType(), candidate.getClassName(), prepared.getJarPath());
        }
        for (String removedAdapterType : removedAdapterTypes) {
            channelRegistry.unregisterAdapterType(removedAdapterType);
            adapterJarPathMap.remove(removedAdapterType);
            platformAdapter.markPluginMissing(removedAdapterType, scanTime, "插件已更新，新的插件包不再提供该适配器");
        }

        pluginRuntimeMap.put(pluginPath, new PluginJarRuntime(prepared.getFingerprint(), prepared.getClassLoader(), deepCopy(prepared.getAdapterRecords())));
        closeQuietly(oldRuntime.getClassLoader());

        List<String> detailLines = new ArrayList<>(prepared.getDetailLines());
        detailLines.add("HOT_UPDATED | " + prepared.getDisplayName()
                + " | oldFingerprint=" + oldRuntime.getFingerprint().getSha256()
                + " | newFingerprint=" + prepared.getFingerprint().getSha256()
                + " | adapter="
                + prepared.getAdapterRecords().stream().map(PlatformChannelAdapterDO::getAdapterType).collect(Collectors.joining(",")));
        String message = String.format("%s：plugin=%s，adapter=%s",
                successMessage,
                prepared.getDisplayName(),
                prepared.getAdapterRecords().stream().map(PlatformChannelAdapterDO::getAdapterType).collect(Collectors.joining(",")));
        return new PluginLoadOutcome(deepCopy(prepared.getAdapterRecords()), detailLines, message, false);
    }

    private PreparedPluginJar preparePluginJar(PluginArchive pluginArchive, LocalDateTime scanTime, boolean forceLoadUnloaded) throws Exception {
        URL[] jarUrls = pluginArchive.getClasspathJars().stream()
                .map(this::toJarUrl)
                .toArray(URL[]::new);
        URLClassLoader classLoader = new URLClassLoader(jarUrls, PaymentChannelAdapter.class.getClassLoader());
        Set<String> adapterClassNames = readAdapterClassNames(classLoader);
        JarFingerprint jarFingerprint = buildJarFingerprint(pluginArchive.getClasspathJars());
        if (adapterClassNames.isEmpty()) {
            return PreparedPluginJar.empty(
                    pluginArchive.getKeyPath(),
                    pluginArchive.getDisplayName(),
                    jarFingerprint,
                    classLoader,
                    "EMPTY | " + pluginArchive.getDisplayName() + " | 未发现 SPI 适配器声明"
            );
        }

        String pluginVersion = readPluginVersion(pluginArchive.getMainJar());
        List<PreparedAdapter> adapters = new ArrayList<>();
        List<PlatformChannelAdapterDO> adapterRecords = new ArrayList<>();
        List<String> detailLines = new ArrayList<>();
        for (String className : adapterClassNames) {
            Class<?> rawClass = Class.forName(className, true, classLoader);
            if (!PaymentChannelAdapter.class.isAssignableFrom(rawClass)) {
                closeQuietly(classLoader);
                throw new IllegalStateException("SPI 声明的类型不是 PaymentChannelAdapter: " + className);
            }
            @SuppressWarnings("unchecked")
            Class<? extends PaymentChannelAdapter> adapterClass = (Class<? extends PaymentChannelAdapter>) rawClass;
            PaymentChannelAdapter adapter = beanFactory.createBean(adapterClass);
            Optional<PlatformChannelAdapterDO> existing = platformAdapter.findByAdapterType(adapter.adapterType());
            if (!forceLoadUnloaded
                    && existing.isPresent()
                    && existing.get().getSourceType() == ChannelAdapterSourceType.PLUGIN
                    && existing.get().getStatus() == ChannelAdapterStatus.UNLOADED) {
                detailLines.add("UNLOADED | " + pluginArchive.getDisplayName() + " | adapter=" + adapter.adapterType() + " | 已手动卸载，跳过自动装载");
                continue;
            }
            adapters.add(new PreparedAdapter(adapter, className));
            adapterRecords.add(buildPluginRecord(adapter, className, pluginArchive, jarFingerprint.getSha256(), pluginVersion, scanTime));
        }

        if (adapterRecords.isEmpty() && detailLines.isEmpty()) {
            detailLines.add("EMPTY | " + pluginArchive.getDisplayName() + " | 未装载任何适配器");
        }

        return new PreparedPluginJar(
                pluginArchive.getKeyPath(),
                pluginArchive.getDisplayName(),
                jarFingerprint,
                classLoader,
                adapters,
                adapterRecords,
                detailLines
        );
    }

    private List<String> unloadRemovedJars(Set<String> currentJarPaths) {
        List<String> detailLines = new ArrayList<>();
        Set<String> loadedJarPaths = new HashSet<>(pluginRuntimeMap.keySet());
        for (String loadedJarPath : loadedJarPaths) {
            if (currentJarPaths.contains(loadedJarPath)) {
                continue;
            }
            PluginJarRuntime runtime = pluginRuntimeMap.remove(loadedJarPath);
            if (runtime == null) {
                continue;
            }
            for (PlatformChannelAdapterDO item : runtime.getLoadedAdapters()) {
                channelRegistry.unregisterAdapterType(item.getAdapterType());
                adapterJarPathMap.remove(item.getAdapterType());
            }
            closeQuietly(runtime.getClassLoader());
            detailLines.add("REMOVED | " + Paths.get(loadedJarPath).getFileName()
                    + " | lastFingerprint=" + runtime.getFingerprint().getSha256()
                    + " | 插件文件已移除，运行时已自动卸载");
            log.warn("[platform] 插件文件已移除，已自动卸载运行时实例: plugin={}", loadedJarPath);
        }
        return detailLines;
    }

    private String findJarPath(String adapterType, PlatformChannelAdapterDO adapter) {
        String jarPath = adapterJarPathMap.get(adapterType);
        if (StringUtils.hasText(jarPath)) {
            return jarPath;
        }
        if (StringUtils.hasText(adapter.getJarFilePath())) {
            return Paths.get(adapter.getJarFilePath()).toAbsolutePath().normalize().toString();
        }
        throw new IllegalStateException("未找到插件路径: " + adapterType);
    }

    private Set<String> readAdapterClassNames(ClassLoader classLoader) throws IOException {
        InputStream inputStream = classLoader.getResourceAsStream(SERVICE_RESOURCE);
        if (inputStream == null) {
            return new LinkedHashSet<>();
        }
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(inputStream, StandardCharsets.UTF_8))) {
            Set<String> result = new LinkedHashSet<>();
            String line;
            while ((line = reader.readLine()) != null) {
                String value = normalizeServiceLine(line);
                if (value != null) {
                    result.add(value);
                }
            }
            return result;
        }
    }

    private String normalizeServiceLine(String line) {
        if (line == null) {
            return null;
        }
        int commentIndex = line.indexOf('#');
        String normalized = (commentIndex >= 0 ? line.substring(0, commentIndex) : line).trim();
        return StringUtils.hasText(normalized) ? normalized : null;
    }

    private Path resolvePluginDir(String configuredDir) {
        Path path = Paths.get(configuredDir);
        if (path.isAbsolute()) {
            return path.normalize();
        }
        return Paths.get(System.getProperty("user.dir")).resolve(path).normalize();
    }

    private List<PluginArchive> discoverPluginArchives(Path pluginDir) throws IOException {
        List<Path> children;
        try (Stream<Path> stream = Files.list(pluginDir)) {
            children = stream
                    .sorted(Comparator.comparing(path -> path.getFileName().toString()))
                    .collect(Collectors.toList());
        }

        List<PluginArchive> pluginArchives = new ArrayList<>();
        Set<String> bundledJarNames = new HashSet<>();
        for (Path child : children) {
            if (!Files.isDirectory(child)) {
                continue;
            }
            PluginArchive pluginArchive = resolveDirectoryArchive(child);
            if (pluginArchive == null) {
                continue;
            }
            pluginArchives.add(pluginArchive);
            pluginArchive.getClasspathJars().stream()
                    .map(path -> path.getFileName().toString())
                    .forEach(bundledJarNames::add);
        }
        for (Path child : children) {
            if (!Files.isRegularFile(child) || !org.apache.commons.lang3.StringUtils.endsWithIgnoreCase(child.getFileName().toString(), JAR_SUFFIX)) {
                continue;
            }
            if (bundledJarNames.contains(child.getFileName().toString())) {
                log.info("[platform] 跳过已被目录插件接管的根目录 jar: {}", child.toAbsolutePath());
                continue;
            }
            pluginArchives.add(new PluginArchive(
                    child.toAbsolutePath().normalize().toString(),
                    child.getFileName().toString(),
                    child,
                    Collections.singletonList(child)
            ));
        }
        pluginArchives.sort(Comparator.comparing(PluginArchive::getDisplayName));
        return pluginArchives;
    }

    private PluginArchive resolvePluginArchive(Path pluginPath) throws IOException {
        if (Files.isDirectory(pluginPath)) {
            PluginArchive pluginArchive = resolveDirectoryArchive(pluginPath);
            if (pluginArchive != null) {
                return pluginArchive;
            }
            throw new IllegalStateException("插件目录中未找到可加载的 jar: " + pluginPath.toAbsolutePath());
        }
        return new PluginArchive(
                pluginPath.toAbsolutePath().normalize().toString(),
                pluginPath.getFileName().toString(),
                pluginPath,
                Collections.singletonList(pluginPath)
        );
    }

    private PluginArchive resolveDirectoryArchive(Path pluginDirectory) throws IOException {
        List<Path> jarFiles;
        try (Stream<Path> stream = Files.walk(pluginDirectory)) {
            jarFiles = stream
                    .filter(path -> Files.isRegularFile(path)
                            && org.apache.commons.lang3.StringUtils.endsWithIgnoreCase(path.getFileName().toString(), JAR_SUFFIX))
                    .sorted(Comparator.comparing(path -> path.toAbsolutePath().normalize().toString()))
                    .collect(Collectors.toList());
        }
        if (jarFiles.isEmpty()) {
            return null;
        }

        Path mainJar = resolveMainJar(pluginDirectory, jarFiles);
        return new PluginArchive(
                pluginDirectory.toAbsolutePath().normalize().toString(),
                pluginDirectory.getFileName().toString(),
                mainJar,
                jarFiles
        );
    }

    private Path resolveMainJar(Path pluginDirectory, List<Path> jarFiles) {
        List<Path> topLevelJars = jarFiles.stream()
                .filter(path -> Objects.equals(path.getParent(), pluginDirectory))
                .collect(Collectors.toList());
        if (topLevelJars.size() == 1) {
            return topLevelJars.get(0);
        }
        if (!topLevelJars.isEmpty()) {
            String directoryName = pluginDirectory.getFileName().toString();
            for (Path jarFile : topLevelJars) {
                if (org.apache.commons.lang3.StringUtils.containsIgnoreCase(jarFile.getFileName().toString(), directoryName)) {
                    return jarFile;
                }
            }
            return topLevelJars.get(0);
        }
        return jarFiles.get(0);
    }

    private URL toJarUrl(Path jarPath) {
        try {
            return jarPath.toUri().toURL();
        } catch (Exception e) {
            throw new IllegalStateException("插件依赖路径转 URL 失败: " + jarPath, e);
        }
    }

    private PlatformChannelAdapterDO buildPluginRecord(PaymentChannelAdapter adapter,
                                                       String className,
                                                       PluginArchive pluginArchive,
                                                       String jarFingerprint,
                                                       String pluginVersion,
                                                       LocalDateTime scanTime) {
        PlatformChannelAdapterDO item = new PlatformChannelAdapterDO();
        item.setAdapterType(adapter.adapterType());
        item.setAdapterName(adapter.adapterName());
        item.setSourceType(ChannelAdapterSourceType.PLUGIN);
        item.setAdapterClassName(className);
        item.setJarFileName(pluginArchive.getDisplayName());
        item.setJarFilePath(pluginArchive.getKeyPath());
        item.setJarFingerprint(jarFingerprint);
        item.setPluginVersion(pluginVersion);
        item.setStatus(ChannelAdapterStatus.LOADED);
        item.setLastScanAt(scanTime);
        item.setLoadedAt(scanTime);
        item.setLastErrorMessage(null);
        item.setRegistered(true);
        return item;
    }

    private List<PlatformChannelAdapterDO> copyCachedRecords(List<PlatformChannelAdapterDO> cached, LocalDateTime scanTime) {
        List<PlatformChannelAdapterDO> copied = deepCopy(cached);
        copied.forEach(item -> {
            item.setStatus(ChannelAdapterStatus.LOADED);
            item.setLastScanAt(scanTime);
            item.setRegistered(true);
            item.setLastErrorMessage(null);
        });
        return copied;
    }

    private List<PlatformChannelAdapterDO> deepCopy(List<PlatformChannelAdapterDO> source) {
        List<PlatformChannelAdapterDO> copied = new ArrayList<>();
        for (PlatformChannelAdapterDO item : source) {
            PlatformChannelAdapterDO clone = new PlatformChannelAdapterDO();
            clone.setAdapterType(item.getAdapterType());
            clone.setAdapterName(item.getAdapterName());
            clone.setSourceType(item.getSourceType());
            clone.setAdapterClassName(item.getAdapterClassName());
            clone.setJarFileName(item.getJarFileName());
            clone.setJarFilePath(item.getJarFilePath());
            clone.setJarFingerprint(item.getJarFingerprint());
            clone.setPluginVersion(item.getPluginVersion());
            clone.setStatus(item.getStatus());
            clone.setLastScanAt(item.getLastScanAt());
            clone.setLoadedAt(item.getLoadedAt());
            clone.setLastErrorMessage(item.getLastErrorMessage());
            clone.setRegistered(item.isRegistered());
            copied.add(clone);
        }
        return copied;
    }

    private JarFingerprint buildJarFingerprint(List<Path> jarFiles) throws IOException {
        MessageDigest digest;
        try {
            digest = MessageDigest.getInstance("SHA-256");
        } catch (Exception e) {
            throw new IllegalStateException("初始化 SHA-256 指纹失败", e);
        }
        long totalSize = 0L;
        long lastModifiedMillis = 0L;
        for (Path jarFile : jarFiles) {
            totalSize += Files.size(jarFile);
            lastModifiedMillis = Math.max(lastModifiedMillis, Files.getLastModifiedTime(jarFile).toMillis());
            digest.update(jarFile.toAbsolutePath().normalize().toString().getBytes(StandardCharsets.UTF_8));
            digest.update(Files.readAllBytes(jarFile));
        }
        return new JarFingerprint(totalSize, lastModifiedMillis, toHex(digest.digest()));
    }

    private String readPluginVersion(Path jarFile) {
        try (JarFile file = new JarFile(jarFile.toFile())) {
            Manifest manifest = file.getManifest();
            if (manifest == null) {
                return null;
            }
            Attributes attributes = manifest.getMainAttributes();
            String version = attributes.getValue("Implementation-Version");
            return StringUtils.hasText(version) ? version.trim() : null;
        } catch (Exception e) {
            log.warn("[platform] 读取插件版本失败: jar={}, reason={}", jarFile.toAbsolutePath(), e.getMessage());
            return null;
        }
    }

    private void recordHistory(String scanBatchNo,
                               Path pluginDir,
                               int scannedJarCount,
                               int loadedAdapterCount,
                               int skippedJarCount,
                               int failedJarCount,
                               PluginScanStatus status,
                               String message,
                               String detailLog,
                               int durationMs,
                               LocalDateTime scanTime) {
        PlatformPluginScanHistoryDO history = new PlatformPluginScanHistoryDO();
        history.setScanBatchNo(scanBatchNo);
        history.setPluginDir(pluginDir.toAbsolutePath().toString());
        history.setScannedJarCount(scannedJarCount);
        history.setLoadedAdapterCount(loadedAdapterCount);
        history.setSkippedJarCount(skippedJarCount);
        history.setFailedJarCount(failedJarCount);
        history.setStatus(status);
        history.setMessage(message);
        history.setDetailLog(detailLog);
        history.setDurationMs(durationMs);
        history.setScannedAt(scanTime);
        platformPluginScanHistoryService.save(history);
    }

    private int toDurationMs(long startNano) {
        return (int) TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - startNano);
    }

    private String firstLine(String message) {
        if (!StringUtils.hasText(message)) {
            return "未知异常";
        }
        int idx = message.indexOf('\n');
        return idx >= 0 ? message.substring(0, idx).trim() : message.trim();
    }

    private String toHex(byte[] bytes) {
        StringBuilder builder = new StringBuilder(bytes.length * 2);
        for (byte value : bytes) {
            builder.append(Character.forDigit((value >> 4) & 0xF, 16));
            builder.append(Character.forDigit(value & 0xF, 16));
        }
        return builder.toString();
    }

    private String firstFingerprint(List<PlatformChannelAdapterDO> adapters) {
        if (adapters == null || adapters.isEmpty()) {
            return null;
        }
        return adapters.get(0).getJarFingerprint();
    }

    private void closeQuietly(URLClassLoader classLoader) {
        if (classLoader == null) {
            return;
        }
        try {
            classLoader.close();
        } catch (IOException ignored) {
        }
    }

    @Value
    private static class PreparedAdapter {
        PaymentChannelAdapter adapter;
        String className;
    }

    @Value
    private static class PreparedPluginJar {
        String jarPath;
        String displayName;
        JarFingerprint fingerprint;
        URLClassLoader classLoader;
        List<PreparedAdapter> adapters;
        List<PlatformChannelAdapterDO> adapterRecords;
        List<String> detailLines;

        static PreparedPluginJar empty(String jarPath,
                                       String displayName,
                                       JarFingerprint fingerprint,
                                       URLClassLoader classLoader,
                                       String detailLine) {
            return new PreparedPluginJar(
                    jarPath,
                    displayName,
                    fingerprint,
                    classLoader,
                    Collections.emptyList(),
                    Collections.emptyList(),
                    Collections.singletonList(detailLine)
            );
        }
    }

    @Value
    private static class PluginJarRuntime {
        JarFingerprint fingerprint;
        URLClassLoader classLoader;
        List<PlatformChannelAdapterDO> loadedAdapters;
    }

    @Value
    private static class PluginArchive {
        String keyPath;
        String displayName;
        Path mainJar;
        List<Path> classpathJars;
    }

    @Value
    private static class JarFingerprint {
        long size;
        long lastModifiedMillis;
        String sha256;

        boolean sameAs(JarFingerprint other) {
            return other != null
                    && size == other.size
                    && lastModifiedMillis == other.lastModifiedMillis
                    && Objects.equals(sha256, other.sha256);
        }
    }

    @Value
    private static class PluginLoadOutcome {
        List<PlatformChannelAdapterDO> loadedAdapters;
        List<String> detailLines;
        String message;
        boolean skippedJar;
    }
}
