package dev.codex.blockstateanalyzer;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.block.Block;
import net.minecraft.state.property.Property;
import net.minecraft.util.Identifier;
import net.minecraft.registry.Registries;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.BufferedWriter;
import java.io.IOException;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

public final class BlockStateAnalyzer implements ClientModInitializer {
    private static final Logger LOGGER = LoggerFactory.getLogger("Block State Analyzer");

    @Override
    public void onInitializeClient() {
        try {
            Report report = collectReport();
            Path output = FabricLoader.getInstance().getGameDir().resolve("blockstates-report.json");
            writeReport(report, output);
            LOGGER.info("Block State Analyzer wrote {} blocks and {} states to {}",
                    report.totalBlocks, report.totalStates, output.toAbsolutePath());
            logNamespaceSummary(report);
        } catch (Exception exception) {
            LOGGER.error("Could not create blockstates-report.json", exception);
        }
    }

    private static Report collectReport() {
        Map<String, NamespaceStats> namespaces = new TreeMap<>();
        List<BlockStats> blocks = new ArrayList<>();
        int totalBlocks = 0;
        long totalStates = 0;

        for (Block block : Registries.BLOCK) {
            Identifier id = Registries.BLOCK.getId(block);
            if (id == null) continue;

            int stateCount = block.getStateManager().getStates().size();
            List<PropertyStats> properties = new ArrayList<>();
            BigInteger combinations = BigInteger.ONE;
            for (Property<?> property : block.getStateManager().getProperties()) {
                List<String> values = propertyValues(property);
                properties.add(new PropertyStats(property.getName(), values));
                combinations = combinations.multiply(BigInteger.valueOf(values.size()));
            }
            properties.sort(Comparator.comparing(p -> p.name));

            String namespace = id.getNamespace();
            NamespaceStats namespaceStats = namespaces.computeIfAbsent(namespace, ignored -> new NamespaceStats());
            namespaceStats.blocks++;
            namespaceStats.states += stateCount;
            blocks.add(new BlockStats(id.toString(), namespace, stateCount, combinations.toString(), properties));
            totalBlocks++;
            totalStates += stateCount;
        }

        blocks.sort(Comparator.comparingInt((BlockStats b) -> b.states).reversed().thenComparing(b -> b.id));
        List<BlockStats> top = new ArrayList<>(blocks.subList(0, Math.min(100, blocks.size())));
        return new Report(totalBlocks, totalStates, namespaces, blocks, top);
    }

    private static List<String> propertyValues(Property<?> property) {
        List<String> values = new ArrayList<>();
        appendPropertyValues(property, values);
        return values;
    }

    private static <T extends Comparable<T>> void appendPropertyValues(Property<T> property, List<String> values) {
        for (T value : property.getValues()) values.add(property.name(value));
    }

    private static void writeReport(Report report, Path output) throws IOException {
        try (BufferedWriter writer = Files.newBufferedWriter(output, StandardCharsets.UTF_8)) {
            Json json = new Json(writer);
            json.objectStart();
            json.field("generated_at", Instant.now().toString());
            FabricLoader loader = FabricLoader.getInstance();
            String minecraftVersion = loader.getModContainer("minecraft")
                    .orElseThrow().getMetadata().getVersion().getFriendlyString();
            json.field("minecraft_version", minecraftVersion);
            json.field("loader", loader.isModLoaded("quilt_loader") ? "Quilt" : "Fabric");
            json.field("total_blocks", report.totalBlocks);
            json.field("total_block_states", report.totalStates);

            json.name("namespaces");
            json.arrayStart();
            for (Map.Entry<String, NamespaceStats> entry : report.namespaces.entrySet()) {
                json.objectStart();
                json.field("namespace", entry.getKey());
                json.field("blocks", entry.getValue().blocks);
                json.field("states", entry.getValue().states);
                json.field("state_share_percent", report.totalStates == 0 ? 0.0 :
                        Math.round(entry.getValue().states * 10000.0 / report.totalStates) / 100.0);
                json.objectEnd();
            }
            json.arrayEnd();

            json.name("top_100_blocks");
            writeBlocks(json, report.topBlocks);
            json.name("blocks");
            writeBlocks(json, report.blocks);
            json.objectEnd();
            json.finish();
        }
    }

    private static void writeBlocks(Json json, List<BlockStats> blocks) throws IOException {
        json.arrayStart();
        for (BlockStats block : blocks) {
            json.objectStart();
            json.field("id", block.id);
            json.field("namespace", block.namespace);
            json.field("state_count", block.states);
            json.field("property_combinations", block.combinations);
            json.name("properties");
            json.arrayStart();
            for (PropertyStats property : block.properties) {
                json.objectStart();
                json.field("name", property.name);
                json.field("value_count", property.values.size());
                json.name("values");
                json.arrayStart();
                for (String value : property.values) json.value(value);
                json.arrayEnd();
                json.objectEnd();
            }
            json.arrayEnd();
            json.objectEnd();
        }
        json.arrayEnd();
    }

    private static void logNamespaceSummary(Report report) {
        LOGGER.info("Registered blocks: {}, block states: {}", report.totalBlocks, report.totalStates);
        report.namespaces.forEach((namespace, stats) -> LOGGER.info(
                "Namespace {}: {} blocks, {} states", namespace, stats.blocks, stats.states));
    }

    private static final class NamespaceStats {
        int blocks;
        long states;
    }

    private static final class PropertyStats {
        final String name;
        final List<String> values;
        PropertyStats(String name, List<String> values) { this.name = name; this.values = values; }
    }

    private static final class BlockStats {
        final String id;
        final String namespace;
        final int states;
        final String combinations;
        final List<PropertyStats> properties;
        BlockStats(String id, String namespace, int states, String combinations, List<PropertyStats> properties) {
            this.id = id;
            this.namespace = namespace;
            this.states = states;
            this.combinations = combinations;
            this.properties = properties;
        }
    }

    private static final class Report {
        final int totalBlocks;
        final long totalStates;
        final Map<String, NamespaceStats> namespaces;
        final List<BlockStats> blocks;
        final List<BlockStats> topBlocks;
        Report(int totalBlocks, long totalStates, Map<String, NamespaceStats> namespaces,
               List<BlockStats> blocks, List<BlockStats> topBlocks) {
            this.totalBlocks = totalBlocks;
            this.totalStates = totalStates;
            this.namespaces = namespaces;
            this.blocks = blocks;
            this.topBlocks = topBlocks;
        }
    }

    private static final class Json {
        private final BufferedWriter out;
        private final List<Boolean> first = new ArrayList<>();
        private String pendingName;
        Json(BufferedWriter out) { this.out = out; }
        void objectStart() throws IOException { beforeValue(); out.write('{'); first.add(true); }
        void objectEnd() throws IOException { out.write('}'); first.remove(first.size() - 1); }
        void arrayStart() throws IOException { beforeValue(); out.write('['); first.add(true); }
        void arrayEnd() throws IOException { out.write(']'); first.remove(first.size() - 1); }
        void name(String name) throws IOException { separator(); string(name); out.write(':'); pendingName = name; }
        void field(String name, String value) throws IOException { name(name); value(value); }
        void field(String name, int value) throws IOException { name(name); out.write(Integer.toString(value)); pendingName = null; }
        void field(String name, long value) throws IOException { name(name); out.write(Long.toString(value)); pendingName = null; }
        void field(String name, double value) throws IOException { name(name); out.write(Double.toString(value)); pendingName = null; }
        void value(String value) throws IOException { beforeValue(); string(value); }
        void finish() throws IOException { out.flush(); }
        private void beforeValue() throws IOException {
            if (pendingName != null) { pendingName = null; return; }
            separator();
        }
        private void separator() throws IOException {
            int index = first.size() - 1;
            if (index >= 0) {
                if (first.get(index)) first.set(index, false);
                else out.write(',');
            }
        }
        private void string(String value) throws IOException {
            out.write('"');
            for (int i = 0; i < value.length(); i++) {
                char c = value.charAt(i);
                switch (c) {
                    case '"': out.write("\\\""); break;
                    case '\\': out.write("\\\\"); break;
                    case '\b': out.write("\\b"); break;
                    case '\f': out.write("\\f"); break;
                    case '\n': out.write("\\n"); break;
                    case '\r': out.write("\\r"); break;
                    case '\t': out.write("\\t"); break;
                    default:
                        if (c < 0x20) out.write(String.format("\\u%04x", (int) c));
                        else out.write(c);
                }
            }
            out.write('"');
        }
    }
}
