package org.mage.plugins.card.images.wizard.diag;

import mage.cards.repository.CardCriteria;
import mage.cards.repository.CardInfo;
import mage.cards.repository.CardRepository;
import mage.cards.repository.ExpansionRepository;
import org.mage.plugins.card.images.CardDownloadData;
import org.mage.plugins.card.images.DownloadPicturesService;
import org.mage.plugins.card.images.ImageCollectionPathGuard;
import org.mage.plugins.card.images.ImageStorageManager;
import org.mage.plugins.card.images.storage.ImageStorage;
import org.mage.plugins.card.images.wizard.plans.ImageCollectionUtilityFiles;
import org.mage.plugins.card.utils.CardImageUtils;

import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Images: quick advisory health check finding foreign files/folders and obsolete set or card entries
 * <p>
 * Rules:
 * - legal items: utility folders (symbols, sets, default, face, downloading, temp), TOK / TOK.zip,
 *   known set folders and ZIP archives, and card/token image filenames matching the current XMage catalog
 *   in any supported format (.webp, .jpg, .jpeg, .png)
 * - illegal items: non-set files/archives in the root (such as symbols.zip or backups), foreign folders,
 *   removed/unknown set folders or ZIPs, and obsolete/renamed card or token files inside valid containers
 * - never offers automatic deletion; reports as optional INFO (does not mark the collection unhealthy
 *   or trigger amber warning banners) and advises copying actively used files to a new empty folder
 *
 * @author JayDi85
 */
public final class ForeignAndObsoleteFilesHealthCheck implements ImageHealthCheck {

    public static final String CHECK_ID = "foreign-and-obsolete-files";
    // PKWARE APPNOTE 4.4.17.1 requires forward slash inside ZIP entry names on all OSes
    private static final char ZIP_ENTRY_SEPARATOR = '/';

    private final Set<String> knownSetKeysOverride;
    private final Map<String, Set<String>> expectedCardBasesBySetOverride;
    private final Map<String, Set<String>> expectedTokenBasesBySetOverride;

    public ForeignAndObsoleteFilesHealthCheck() {
        this(null, null, null);
    }

    ForeignAndObsoleteFilesHealthCheck(Set<String> knownSetKeysOverride,
                                       Map<String, Set<String>> expectedCardBasesBySetOverride,
                                       Map<String, Set<String>> expectedTokenBasesBySetOverride) {
        this.knownSetKeysOverride = knownSetKeysOverride;
        this.expectedCardBasesBySetOverride = expectedCardBasesBySetOverride;
        this.expectedTokenBasesBySetOverride = expectedTokenBasesBySetOverride;
    }

    @Override
    public String getId() {
        return CHECK_ID;
    }

    @Override
    public String getCategory() {
        return "Foreign & Obsolete Files";
    }

    @Override
    public List<ImageHealthIssue> check(ImageCollectionSnapshot snapshot,
                                        ImageDiagnosticsMode mode,
                                        BooleanSupplier cancelCheck) {
        Path root = snapshot.getRootPath();
        if (!Files.isDirectory(root)) {
            return Collections.emptyList();
        }

        Map<String, String> containerKeyToRepoSetCode = Collections.emptyMap();
        Set<String> knownSetKeys;
        if (knownSetKeysOverride != null) {
            knownSetKeys = normalizeUppercaseSet(knownSetKeysOverride);
        } else {
            containerKeyToRepoSetCode = loadContainerKeyToRepoSetCode();
            knownSetKeys = containerKeyToRepoSetCode.isEmpty()
                    ? Collections.emptySet()
                    : buildKnownSetKeys(containerKeyToRepoSetCode.keySet());
        }

        ImageStorage activeStorage = ImageStorageManager.getActiveStorage();
        ScanStats stats = new ScanStats();
        List<Path> validSetDirs = new ArrayList<>();
        List<Path> validSetZips = new ArrayList<>();
        Path tokDir = null;
        Path tokZip = null;

        try (DirectoryStream<Path> stream = Files.newDirectoryStream(root)) {
            for (Path child : stream) {
                if (cancelCheck.getAsBoolean()) {
                    return Collections.emptyList();
                }
                String name = child.getFileName().toString();
                String lower = name.toLowerCase(Locale.ENGLISH);

                if (Files.isDirectory(child)) {
                    if (ImageStorage.isUtilityFolderName(name)) {
                        continue;
                    }
                    if (ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(name)) {
                        tokDir = child;
                    } else if (ImageStorage.isCardContainerName(name, knownSetKeys)) {
                        validSetDirs.add(child);
                    } else {
                        stats.record(child.toString(), ImageCollectionUtilityFiles.calculateDirectoryBytes(child));
                    }
                } else if (Files.isRegularFile(child)) {
                    if (lower.endsWith(".tmp")
                            || lower.endsWith(".thumb.zip")
                            || activeStorage.isActiveStagingPath(child)
                            || ImageCollectionPathGuard.isOsJunkFileName(name)) {
                        continue;
                    }
                    if (ImageStorage.isCardContainerZipFileName(name, knownSetKeys)) {
                        String stem = name.substring(0, name.length() - 4);
                        if (ImageStorage.TOKENS_CONTAINER_KEY.equalsIgnoreCase(stem)) {
                            tokZip = child;
                        } else {
                            validSetZips.add(child);
                        }
                    } else {
                        stats.record(child.toString(), getFileSizeQuietly(child));
                    }
                }
            }
        } catch (IOException ignored) {
            return Collections.emptyList();
        }

        // Check card filenames inside valid set containers when catalog data is available
        if (!cancelCheck.getAsBoolean() && (!validSetDirs.isEmpty() || !validSetZips.isEmpty())) {
            Map<String, Set<String>> expectedCardBases = resolveExpectedCardBases(
                    validSetDirs, validSetZips, containerKeyToRepoSetCode
            );
            if (!expectedCardBases.isEmpty()) {
                for (Path setDir : validSetDirs) {
                    if (cancelCheck.getAsBoolean()) {
                        return Collections.emptyList();
                    }
                    String setKey = setDir.getFileName().toString().toUpperCase(Locale.ENGLISH);
                    checkSetFolder(setDir, expectedCardBases.get(setKey), activeStorage, stats, cancelCheck);
                }
                for (Path setZip : validSetZips) {
                    if (cancelCheck.getAsBoolean()) {
                        return Collections.emptyList();
                    }
                    String fileName = setZip.getFileName().toString();
                    String setKey = fileName.substring(0, fileName.length() - 4).toUpperCase(Locale.ENGLISH);
                    checkSetZip(setZip, setKey, expectedCardBases.get(setKey), stats, cancelCheck);
                }
            }
        }

        // Check token filenames inside TOK folder and TOK.zip when catalog data is available
        if (!cancelCheck.getAsBoolean() && (tokDir != null || tokZip != null)) {
            Map<String, Set<String>> expectedTokenBases = resolveExpectedTokenBases(containerKeyToRepoSetCode);
            if (!expectedTokenBases.isEmpty()) {
                if (tokDir != null) {
                    checkTokenFolder(tokDir, expectedTokenBases, activeStorage, stats, cancelCheck);
                }
                if (tokZip != null && !cancelCheck.getAsBoolean()) {
                    checkTokenZip(tokZip, expectedTokenBases, stats, cancelCheck);
                }
            }
        }

        if (stats.count == 0) {
            return Collections.emptyList();
        }
        Collections.sort(stats.items, String.CASE_INSENSITIVE_ORDER);

        String impact = stats.bytes > 0L
                ? stats.count + " item(s), " + ImageCollectionUtilityFiles.formatBytes(stats.bytes)
                : stats.count + " item(s)";

        return Collections.singletonList(ImageHealthIssue.builder(
                        CHECK_ID,
                        getCategory(),
                        ImageHealthSeverity.INFO,
                        "Found " + stats.count + " foreign or obsolete file(s)/folder(s) not used by XMage"
                )
                .details("The images folder contains files, folders, or obsolete set/card entries that XMage does not use "
                        + "(for example, symbols.zip, removed set folders/ZIPs, or renamed card files). "
                        + "Different container types (ZIP/Folders) and image formats (.webp/.jpg/.png) are allowed here. "
                        + "No automatic deletion is provided; to keep only actively used files, switch to a new empty folder "
                        + "(Change folder...) and run 'Copy existing collection here' (or 'Merge with another collection').")
                .impactText(impact)
                .affectedCount(stats.count)
                .samplePath(stats.items.isEmpty() ? stats.samplePath : stats.items.get(0))
                .affectedItems(stats.items)
                .fixSelectedByDefault(false)
                .plannedActionText("Copy to a new empty folder (manual)")
                .build());
    }

    private void checkSetFolder(Path setDir,
                                Set<String> allowedBases,
                                ImageStorage activeStorage,
                                ScanStats stats,
                                BooleanSupplier cancelCheck) {
        if (allowedBases == null || allowedBases.isEmpty()) {
            return;
        }
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(setDir)) {
            for (Path child : stream) {
                if (cancelCheck.getAsBoolean()) {
                    return;
                }
                String name = child.getFileName().toString();
                if (Files.isDirectory(child)) {
                    stats.record(child.toString(), ImageCollectionUtilityFiles.calculateDirectoryBytes(child));
                    continue;
                }
                if (!Files.isRegularFile(child)) {
                    continue;
                }
                if (name.toLowerCase(Locale.ENGLISH).endsWith(".tmp")
                        || activeStorage.isActiveStagingPath(child)
                        || ImageCollectionPathGuard.isOsJunkFileName(name)) {
                    continue;
                }
                String base = ImageStorage.stripKnownImageExtension(name);
                if (base == null || !allowedBases.contains(base.toLowerCase(Locale.ENGLISH))) {
                    stats.record(child.toString(), getFileSizeQuietly(child));
                }
            }
        } catch (IOException ignored) {
            // unreadable folder handled by other checks
        }
    }

    private void checkSetZip(Path zipPath,
                             String setKeyUpper,
                             Set<String> allowedBases,
                             ScanStats stats,
                             BooleanSupplier cancelCheck) {
        if (allowedBases == null || allowedBases.isEmpty()) {
            return;
        }
        try (ZipFile zf = new ZipFile(zipPath.toFile())) {
            Enumeration<? extends ZipEntry> entries = zf.entries();
            while (entries.hasMoreElements()) {
                if (cancelCheck.getAsBoolean()) {
                    return;
                }
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String normalized = normalizeZipEntryPath(entry.getName());
                int slash = normalized.indexOf(ZIP_ENTRY_SEPARATOR);
                if (slash <= 0 || slash != normalized.lastIndexOf(ZIP_ENTRY_SEPARATOR)) {
                    stats.record(zipPath + "!" + entry.getName(), Math.max(0L, entry.getSize()));
                    continue;
                }
                String entrySet = normalized.substring(0, slash);
                String fileName = normalized.substring(slash + 1);
                if (ImageCollectionPathGuard.isOsJunkFileName(fileName)) {
                    continue;
                }
                String base = ImageStorage.stripKnownImageExtension(fileName);
                if (!entrySet.equalsIgnoreCase(setKeyUpper)
                        || base == null
                        || !allowedBases.contains(base.toLowerCase(Locale.ENGLISH))) {
                    stats.record(zipPath + "!" + entry.getName(), Math.max(0L, entry.getSize()));
                }
            }
        } catch (IOException ignored) {
            // corrupt or locked archive handled by ZeroByteAndBrokenArchivesHealthCheck
        }
    }

    private void checkTokenFolder(Path tokDir,
                                  Map<String, Set<String>> expectedTokenBases,
                                  ImageStorage activeStorage,
                                  ScanStats stats,
                                  BooleanSupplier cancelCheck) {
        try (DirectoryStream<Path> stream = Files.newDirectoryStream(tokDir)) {
            for (Path child : stream) {
                if (cancelCheck.getAsBoolean()) {
                    return;
                }
                String name = child.getFileName().toString();
                if (Files.isDirectory(child)) {
                    Set<String> allowed = expectedTokenBases.get(name.toUpperCase(Locale.ENGLISH));
                    if (allowed == null || allowed.isEmpty()) {
                        stats.record(child.toString(), ImageCollectionUtilityFiles.calculateDirectoryBytes(child));
                    } else {
                        checkSetFolder(child, allowed, activeStorage, stats, cancelCheck);
                    }
                } else if (Files.isRegularFile(child)) {
                    if (name.toLowerCase(Locale.ENGLISH).endsWith(".tmp")
                            || activeStorage.isActiveStagingPath(child)
                            || ImageCollectionPathGuard.isOsJunkFileName(name)) {
                        continue;
                    }
                    stats.record(child.toString(), getFileSizeQuietly(child));
                }
            }
        } catch (IOException ignored) {
            // best-effort scan
        }
    }

    private void checkTokenZip(Path tokZip,
                               Map<String, Set<String>> expectedTokenBases,
                               ScanStats stats,
                               BooleanSupplier cancelCheck) {
        try (ZipFile zf = new ZipFile(tokZip.toFile())) {
            Enumeration<? extends ZipEntry> entries = zf.entries();
            while (entries.hasMoreElements()) {
                if (cancelCheck.getAsBoolean()) {
                    return;
                }
                ZipEntry entry = entries.nextElement();
                if (entry.isDirectory()) {
                    continue;
                }
                String normalized = normalizeZipEntryPath(entry.getName());
                int slash = normalized.indexOf(ZIP_ENTRY_SEPARATOR);
                if (slash <= 0 || slash != normalized.lastIndexOf(ZIP_ENTRY_SEPARATOR)) {
                    stats.record(tokZip + "!" + entry.getName(), Math.max(0L, entry.getSize()));
                    continue;
                }
                String tokSetUpper = normalized.substring(0, slash).toUpperCase(Locale.ENGLISH);
                String fileName = normalized.substring(slash + 1);
                if (ImageCollectionPathGuard.isOsJunkFileName(fileName)) {
                    continue;
                }
                Set<String> allowed = expectedTokenBases.get(tokSetUpper);
                String base = ImageStorage.stripKnownImageExtension(fileName);
                if (allowed == null
                        || base == null
                        || !allowed.contains(base.toLowerCase(Locale.ENGLISH))) {
                    stats.record(tokZip + "!" + entry.getName(), Math.max(0L, entry.getSize()));
                }
            }
        } catch (IOException ignored) {
            // corrupt or locked archive handled by ZeroByteAndBrokenArchivesHealthCheck
        }
    }

    private Map<String, Set<String>> resolveExpectedCardBases(List<Path> validSetDirs,
                                                              List<Path> validSetZips,
                                                              Map<String, String> containerKeyToRepoSetCode) {
        if (expectedCardBasesBySetOverride != null) {
            return normalizeExpectedMap(expectedCardBasesBySetOverride);
        }
        if (containerKeyToRepoSetCode.isEmpty()) {
            return Collections.emptyMap();
        }
        Set<String> repoCodesToQuery = new LinkedHashSet<>();
        for (Path dir : validSetDirs) {
            String repoCode = containerKeyToRepoSetCode.get(dir.getFileName().toString().toUpperCase(Locale.ENGLISH));
            if (repoCode != null) {
                repoCodesToQuery.add(repoCode);
            }
        }
        for (Path zip : validSetZips) {
            String name = zip.getFileName().toString();
            String keyUpper = name.substring(0, name.length() - 4).toUpperCase(Locale.ENGLISH);
            String repoCode = containerKeyToRepoSetCode.get(keyUpper);
            if (repoCode != null) {
                repoCodesToQuery.add(repoCode);
            }
        }
        if (repoCodesToQuery.isEmpty()) {
            return Collections.emptyMap();
        }

        List<CardInfo> cards = CardRepository.instance.findCards(
                new CardCriteria().setCodes(new ArrayList<>(repoCodesToQuery)).nightCard(null)
        );
        if (cards == null || cards.isEmpty()) {
            return Collections.emptyMap();
        }
        List<CardDownloadData> catalog = DownloadPicturesService.buildDownloadCatalog(cards, false);
        Map<String, Set<String>> result = new LinkedHashMap<>();
        for (CardDownloadData card : catalog) {
            String setKey = ImageStorage.getContainerKey(card).toUpperCase(Locale.ENGLISH);
            String baseLower = CardImageUtils.buildCardOrTokenFileNameWithoutExtension(card).toLowerCase(Locale.ENGLISH);
            result.computeIfAbsent(setKey, k -> new HashSet<>()).add(baseLower);
        }
        return result;
    }

    private Map<String, Set<String>> resolveExpectedTokenBases(Map<String, String> containerKeyToRepoSetCode) {
        if (expectedTokenBasesBySetOverride != null) {
            return normalizeExpectedMap(expectedTokenBasesBySetOverride);
        }
        if (containerKeyToRepoSetCode.isEmpty()) {
            return Collections.emptyMap();
        }
        List<CardDownloadData> tokens = DownloadPicturesService.buildDownloadCatalog(Collections.emptyList(), true);
        if (tokens.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, Set<String>> result = new LinkedHashMap<>();
        for (CardDownloadData token : tokens) {
            String setKey = ImageStorage.getNormalizedSetDir(token).toUpperCase(Locale.ENGLISH);
            String baseLower = CardImageUtils.buildCardOrTokenFileNameWithoutExtension(token).toLowerCase(Locale.ENGLISH);
            result.computeIfAbsent(setKey, k -> new HashSet<>()).add(baseLower);
        }
        return result;
    }

    private static Map<String, String> loadContainerKeyToRepoSetCode() {
        List<String> setCodes = ExpansionRepository.instance.getSetCodes();
        if (setCodes == null || setCodes.isEmpty()) {
            return Collections.emptyMap();
        }
        Map<String, String> map = new LinkedHashMap<>(setCodes.size());
        for (String code : setCodes) {
            if (code != null && !code.trim().isEmpty()) {
                String containerKey = CardImageUtils.fixSetNameForWindows(code.trim().toUpperCase(Locale.ENGLISH));
                map.put(containerKey, code);
            }
        }
        return map;
    }

    private static Set<String> buildKnownSetKeys(Set<String> containerKeys) {
        Set<String> keys = new LinkedHashSet<>(containerKeys.size() + 1);
        keys.add(ImageStorage.TOKENS_CONTAINER_KEY);
        keys.addAll(containerKeys);
        return keys;
    }

    private static Set<String> normalizeUppercaseSet(Set<String> input) {
        Set<String> result = new LinkedHashSet<>(input.size() + 1);
        result.add(ImageStorage.TOKENS_CONTAINER_KEY);
        for (String s : input) {
            if (s != null && !s.trim().isEmpty()) {
                result.add(s.trim().toUpperCase(Locale.ENGLISH));
            }
        }
        return result;
    }

    private static Map<String, Set<String>> normalizeExpectedMap(Map<String, Set<String>> input) {
        Map<String, Set<String>> result = new LinkedHashMap<>(input.size());
        for (Map.Entry<String, Set<String>> e : input.entrySet()) {
            if (e.getKey() == null || e.getValue() == null) {
                continue;
            }
            Set<String> lowerBases = new HashSet<>(e.getValue().size());
            for (String base : e.getValue()) {
                if (base != null && !base.isEmpty()) {
                    lowerBases.add(base.toLowerCase(Locale.ENGLISH));
                }
            }
            result.put(e.getKey().trim().toUpperCase(Locale.ENGLISH), lowerBases);
        }
        return result;
    }

    private static String normalizeZipEntryPath(String entryName) {
        String normalized = entryName.replace('\\', ZIP_ENTRY_SEPARATOR);
        while (!normalized.isEmpty() && normalized.charAt(0) == ZIP_ENTRY_SEPARATOR) {
            normalized = normalized.substring(1);
        }
        return normalized;
    }

    private static long getFileSizeQuietly(Path file) {
        try {
            return Files.size(file);
        } catch (IOException e) {
            return 0L;
        }
    }

    private static final class ScanStats {
        int count = 0;
        long bytes = 0L;
        String samplePath = null;
        final List<String> items = new ArrayList<>();

        void record(String path, long sizeBytes) {
            count++;
            bytes += Math.max(0L, sizeBytes);
            if (samplePath == null) {
                samplePath = path;
            }
            if (path != null && !path.isEmpty() && items.size() < ImageHealthIssue.MAX_RECORDED_ITEMS) {
                items.add(path);
            }
        }
    }
}
