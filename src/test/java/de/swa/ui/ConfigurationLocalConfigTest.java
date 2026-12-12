package de.swa.ui;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class ConfigurationLocalConfigTest {

	@TempDir
	Path dir;

	private File write(String name, String... lines) throws IOException {
		Path p = dir.resolve(name);
		Files.write(p, Arrays.asList(lines), StandardCharsets.ISO_8859_1);
		return p.toFile();
	}

	@Test
	void withoutLocalFile_theDefaultsApply() throws IOException {
		File defaults = write("gmaf.config", "# comment", "", "collectionPath = collection", "uiMode = dark");

		List<String> lines = Configuration.effectiveConfigLines(defaults, dir.resolve("missing").toFile());

		assertEquals(Arrays.asList("collectionPath = collection", "uiMode = dark"), lines);
	}

	@Test
	void localKeysReplaceTheirDefaults_andLeaveTheRestAlone() throws IOException {
		File defaults = write("gmaf.config", "collectionPath = collection", "graphCodeRepository = graphcodes", "uiMode = dark");
		File local = write("gmaf.local.config", "# mine", "graphCodeRepository=gc-football", "uiMode = light");

		List<String> lines = Configuration.effectiveConfigLines(defaults, local);

		assertEquals(Arrays.asList("collectionPath = collection", "graphCodeRepository=gc-football", "uiMode = light"), lines);
	}

	@Test
	void aLocalCollectionPathReplacesAllDefaultOnes_andRepeatsStillAddUp() throws IOException {
		File defaults = write("gmaf.config", "collectionPath = collection", "collectionPath = more", "uiMode = dark");
		File local = write("gmaf.local.config", "collectionPath = /data/a", "collectionPath = /data/b");

		List<String> lines = Configuration.effectiveConfigLines(defaults, local);

		assertEquals(Arrays.asList("uiMode = dark", "collectionPath = /data/a", "collectionPath = /data/b"), lines);
	}
}
