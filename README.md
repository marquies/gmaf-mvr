[![Java CI with Maven](https://github.com/marquies/gmaf-mvr/actions/workflows/maven.yml/badge.svg)](https://github.com/marquies/gmaf-mvr/actions/workflows/maven.yml)
# GMAF (MVR Edition)

GMAF is a Java media-analysis framework for feature extraction, graph-based representation, metadata enrichment, and semantic extension. This fork adds MVR-specific integrations and a plugin pipeline for video/image processing.

## Status

- **Default branch:** `master`
- **CI:** Java CI with Maven on `master`
- **JDK:** build on JDK 17+; CI runs Temurin JDK 21

## Prerequisites

- JDK 17 or 21 (recommended); CI uses Java 21
- Maven 3.8+
- Git

## Build and Test

```bash
# run unit tests
mvn -B test

# build artifacts without tests
mvn -B package -DskipTests

# install into local Maven repository
mvn -B install -DskipTests
```

Runs JUnit via Maven Surefire. Test sources are under `src/test`.

### Artifact

- Group/artifact: `de.swa:gmaf-mvr`, version in `pom.xml`
- Type: `jar`
- Final name: `GMAF`

## Project Structure

```
.
├── src/main/java
│   └── de/swa
│       ├── gc                     # graph code collection, IO and metrics
│       │   └── processing         # collection-level similarity / recommendation processors
│       ├── gmaf                   # core framework: session factory, plugin chain, UI helpers
│       │   ├── api
│       │   ├── extensions         # semantic extensions, stemming, dictionary defaults
│       │   └── plugin             # plugin API, fusion, video splitting, shot detection, EXIF
│       │       └── fusion         # spatial / union feature-fusion strategies
│       ├── mmfg                   # metadata / semantic models and builders
│       │   ├── builder            # flatteners / unflatteners (JSON, XML, EXIF exports)
│       │   └── extension          # semantic models (SMFG / ESMMFG)
│       ├── ui                     # collection, configuration, and logging helpers
│       └── importers              # RSS and feed ingestion
├── src/test/java
│   └── de/swa/gc, gmaf, mmfg, ui  # unit tests over core, graph and collection logic
├── conf                           # runtime configuration
├── dictionary                      # word lists and linguistic data for semantic extension
├── doc                            # published Javadoc
├── export                         # example export outputs (graphml/json/neo4j)
└── collection                      # sample assets used by tests/examples
```

## Core Modules

### `de.swa.gc` — Graph Code Layer
Graph Codes are the compact 2D graph representations of multimedia features. Key classes:
- **`GraphCode`**: Dictionary + adjacency matrix model; serializable to JSON.
- **`GraphCodeCollection`**: Static utilities to union, subtract, stop-word detection and summarisation of Graph Code collections.
- **`GraphCodeGenerator`**: Builds a `GraphCode` from an `MMFG` tree by iterating vocabulary nodes and relationship edges.
- **`GraphCodeIO`**: JSON-backed file transport for Graph Codes (read / write / asJson).
- **`GraphCodeMetric`**: Tri-metric similarity calculator (node, edge, type-match).

### `de.swa.gmaf` — Core Framework
- **`GMAF`**: Entry point for asset processing. Wires a singleton `PluginChain` and delegates per-asset work.
- **`PluginChain`**: Loads plugins from `conf/plugin.config` and orchestrates general vs. detail (recursive) processing. Handles bounding-box crop & re-entry for recursive plugins.
- **`GMAF_Plugin`**: Interface every plugin implements (`process`, `canProcess`, `isGeneralPlugin`, `providesRecoursiveData`, `getDetectedNodes`).
- **`TempFileProvider` / `TempURLProvider`**: Materialise byte assets to disk or FTP-backed URL space for plugins that require file/URL inputs.

### `de.swa.gmaf.plugin` — Plugin Pipeline & Fusion
- **Built-in plugins**: `ExifHandler` (EXIF thumbnail/metadata extraction), video-splitting / shot-detection, and cloud-vision stubs.
- **`FeatureFusionPlugin`**: Two-plugin fusion interface; combines two plugins before merging into the target `MMFG`.
- **`FeatureFusionStrategy`**: Optimisation pass after fusion.
  - **`SpacialFeatureFusion`**: Adds `RELATION_NEXT_TO / ABOVE / UNDER` composition edges from bounding-box coords.
  - **`UnionFeatureFusion`**: Union of node sets across a collection.

### `de.swa.mmfg` — Metadata / Semantic Models
- **`MMFG`**: Root model — nodes, time ranges, locations, security, and nested collection elements.
- **`Node`**: Vocabulary item carrying technical attributes, semantic/composition relationships, and timeranges.
- **`GeneralMetadata` / `Security` / `Location` / `TechnicalAttribute`**: Structured asset metadata.
- **Builders (`de.swa.mmfg.builder`)**:
  - `FeatureVectorBuilder`: EXIF-backed factory, merge & flatten/unflatten helpers.
  - `JsonFlattener` / `XMLEncodeDecode` / `DetectionExporter`: Serialisation formats (JSON, XML, detection XML).
- **Extensions (`de.swa.mmfg.extension`)**: SMFG / ESMMFG graphs and language-model wrappers.

### `de.swa.ui` — Runtime Helpers
- **`MMFGCollection` / `DefaultMMFGCollection` / `MvMMFGCollection`**: In-memory or MV-backed collection stores.
- **`MMFGCollectionFactory`**: Session-scoped or global collection creation.
- **`Configuration`**: Typed wrapper over `conf/gmaf.config`; validates folders and exposes builder-pattern accessors.

## Runtime and Configuration

Runtime behavior is controlled by files in `conf/`. This repo only defines default configuration; downstream modules may override at runtime.

### `conf/gmaf.config`
Key properties:
- `collectionPath`, `collectionName` — where assets live and the friendly collection name.
- `graphCodeRepository`, `mmfgRepository`, `exportFolder`, `thumbnailFolder` — cache directories.
- `fileExtensions` — extensions accepted by the framework (e.g. `jpg,mp4`).
- `maxNodes`, `maxRecursions`, `autoProcess`, `uiMode` — runtime limits and UI theme.
- `semanticExtension` — pluggable semantic extension class.
- `collectionProcessor` — pluggable collection processor (e.g. `DefaultCollectionProcessor`) for scaled similarity/recommendation runs.
- `collectionManager` — collection implementation class (default `DefaultMMFGCollection`).

### `conf/gmaf.local.config` — your own settings
`conf/gmaf.config` holds the shared defaults and should not carry anyone's machine-specific
paths. Put your own settings in `conf/gmaf.local.config` instead: it is git-ignored, and
every key it sets replaces that key from `conf/gmaf.config`; everything else keeps the
default. List only what you change, e.g.

```
collectionPath = /path/to/my/assets
graphCodeRepository = gc-my-assets
```

Several `collectionPath` lines in the local file add up, and together replace the default ones.

### `conf/plugin.config`
Line-delimited, class-per-plugin. Empty lines and `#` comments are ignored. Built-in stubs (EXIF, Google Vision, MPEG7 importers, text detection) are included but commented out; add or remove entries to change the active plugin set.

## Dependencies

Libraries included on the compile classpath are defined in `pom.xml`.

Highlights:
- Apache Jena
- Lucene
- XStream
- ROME
- Neo4j JDBC
- FlatLaf UI toolkit
- Google Gson
- Apache Commons Imaging (EXIF)

## CI/CD

Workflow: `.github/workflows/maven.yml`

- Build job: `mvn -B package`
- Branches: `master` is the only long-lived branch. Open pull requests against it.
- Snapshots: every push to `master` publishes the `-SNAPSHOT` version from `pom.xml` to GitHub Packages.
- Releases: pushing a tag such as `v1.0.7` builds and tests that commit, publishes version `1.0.7` to GitHub Packages and creates a GitHub Release with the JAR.
- After a release, `pom.xml` on `master` moves to the next `-SNAPSHOT` version. GitHub Packages does not overwrite a published version, so a release version left on `master` makes every snapshot publish fail with 409 Conflict.
- Test results: JUnit report action writes `**/target/surefire-reports/TEST-*.xml`
- Code coverage: JaCoCo instruments tests and writes `target/site/jacoco/` (HTML/XML/CSV).
  The workflow prints a line-coverage summary to the job summary, uploads the full
  report as the `jacoco-coverage-report` build artifact, and posts a coverage
  comment on pull requests via `madrapps/jacoco-report`.

## Samples and Exports

The `export/` directory contains generated outputs such as GraphML, JSON, XML, and Neo4j-ready exports based on the sample collection.

### Sample video

`collection/kitten-jumping-on-bamboo-mat.mp4` (4.3 s, 854×480, H.264/AAC) is the collection's video sample. It is "Kitten jumping on bamboo mat" by Fumikas Sagisavas, [CC0](https://creativecommons.org/publicdomain/zero/1.0/), from [Wikimedia Commons](https://commons.wikimedia.org/wiki/File:Kitten_jumping_on_bamboo_mat.webm), converted from WebM.

No processing plugin is enabled in `conf/plugin.config`, so its MMFG `mmfgs/kitten-jumping-on-bamboo-mat.mp4.mmfg` is annotated by hand (`detectedBy = manual`):

- the whole clip: `animal` → `cat` → `kitten` (`white`, `fur`, `pink ears`, `paws`, `tail`), `bamboo mat` (`round`, `brown`), `wooden floor`, `indoor` (`top view`)
- timed actions, in ms from the start: `jumping` 0–1000, `turning` 1000–1700, `crouching` and `grooming` → `licking paws` 1700–4333
- `shot0` spans the whole clip (0–4333 ms); the web UI player takes the clip's time range from it

### Sample CMMCO

`collection/vr-session-with-heart-rate.cmmco` is a CMMCO (a ZIP with a `manifest.json`) from a
VR session on a Meta Quest headset on 2024-05-02, published with the consent of the person who
recorded it. `manifest.json` lists its parts:

- `MMCO`, `renderedvideo`: the headset's screen recording (`com.DefaultCompany.MyProject-20240502-201538.mp4`, 14.5 s, 1920x1080, silent audio track)
- `PD`, `heartrate`: a Garmin activity (`.fit`) with two CSV exports; `*.fit_data.csv` has one row per second with timestamp, altitude and heart rate (70 to 86 bpm)
- `SRD`, `scenegraph`: the headset's Android log during the session (`odh_logs_*.txt`)

Its MMFG `mmfgs/vr-session-with-heart-rate.cmmco.mmfg` is annotated by hand (`detectedBy = manual`):
`virtual reality`, `heart rate`, `scene graph`, the low-poly `virtual world` with `tree`, `lawn`
and `sky`, and timed nodes in ms from the start of the video: `menu` 0-2000, `avatar` 4000-9500,
`controller` 6000-7500, `looking around` 9500-14451. `fileExtensions` in `conf/gmaf.config`
includes `cmmco`, so the collection picks it up.

## Contributing

Keep changes aligned with the existing package layout and Maven build. Add tests alongside changed code, and run `mvn test` before submitting work.

## Changelog

See [CHANGELOG.md](https://github.com/marquies/gmaf-mvr/blob/master/CHANGELOG.md).
