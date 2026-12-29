import java.io.IOException;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.Inflater;

/**
 * Turns tools/mojang_assets.txt (version, path in that version's client jar, path in our mod) into
 * src/main/resources/mojang_assets.tsv, which tells the mod which bytes of which jar to download.
 * "1.14 programmer_art" as the version reads that version's Programmer Art pack instead of its jar. An optional fourth
 * column "x,y" takes a single 16x16 tile out of an old terrain.png.
 * Run from the repo root with Java 17+: java tools/MojangAssetManifest.java
 */
public class MojangAssetManifest {

	private static final String VERSIONS = "https://piston-meta.mojang.com/mc/game/version_manifest_v2.json";
	private static final Path JARS = Path.of("build/mojang-jars");

	private record Entry(long headerOffset, int compressedSize, int size, int method) {}

	public static void main(String[] args) throws Exception {
		Map<String, List<String[]>> byVersion = new TreeMap<>();
		for (String line : Files.readAllLines(Path.of("tools/mojang_assets.txt"))) {
			if (line.isBlank() || line.startsWith("#")) continue;
			String[] parts = line.split("\t");
			byVersion.computeIfAbsent(parts[0], v -> new ArrayList<>()).add(parts);
		}

		String versions = new String(read(VERSIONS), StandardCharsets.UTF_8);
		StringBuilder out = new StringBuilder();
		int count = 0;
		for (Map.Entry<String, List<String[]>> version : byVersion.entrySet()) {
			String source = version.getKey();
			String id = source.split(" ")[0];
			String meta = new String(read(find(versions, "\"id\":\\s*\"" + Pattern.quote(id) + "\"[^}]*?\"url\":\\s*\"([^\"]+)\"")), StandardCharsets.UTF_8);
			String url, sha1;
			if (source.endsWith(" programmer_art")) {
				String index = new String(read(find(meta, "\"assetIndex\":\\s*\\{[^}]*?\"url\":\\s*\"([^\"]+)\"")), StandardCharsets.UTF_8);
				sha1 = find(index, "\"minecraft/resourcepacks/programmer_art\\.zip\":\\s*\\{[^}]*?\"hash\":\\s*\"([^\"]+)\"");
				url = "https://resources.download.minecraft.net/" + sha1.substring(0, 2) + "/" + sha1;
			} else {
				String client = find(meta, "\"client\":\\s*(\\{[^}]*\"url\"[^}]*\\})");
				url = find(client, "\"url\":\\s*\"([^\"]+)\"")
						.replace("https://launcher.mojang.com/", "https://piston-data.mojang.com/");
				sha1 = find(client, "\"sha1\":\\s*\"([^\"]+)\"");
			}
			Path jar = download(source, url, sha1);

			out.append("jar\t").append(source).append('\t').append(url).append('\n');
			try (RandomAccessFile file = new RandomAccessFile(jar.toFile(), "r")) {
				Map<String, Entry> entries = readCentralDirectory(file);
				for (String[] parts : version.getValue()) {
					Entry entry = entries.get(parts[1]);
					if (entry == null) throw new IOException(source + " has no " + parts[1]);
					ByteBuffer header = read(file, entry.headerOffset, 30);
					long offset = entry.headerOffset + 30 + (header.getShort(26) & 0xFFFF) + (header.getShort(28) & 0xFFFF);
					byte[] data = read(file, offset, entry.compressedSize).array();
					if (entry.method == 8) {
						Inflater inflater = new Inflater(true);
						inflater.setInput(data);
						data = new byte[entry.size];
						if (inflater.inflate(data) != entry.size) throw new IOException("Bad entry " + parts[1]);
						inflater.end();
					}
					out.append("file\t").append(parts[2]).append('\t').append(offset).append('\t').append(entry.compressedSize)
							.append('\t').append(entry.size).append('\t').append(entry.method).append('\t').append(sha1(data))
							.append(parts.length > 3 ? "\t" + parts[3] : "").append('\n');
					count++;
				}
			}
		}
		Files.writeString(Path.of("src/main/resources/mojang_assets.tsv"), out);
		System.out.println("Wrote " + count + " files from " + byVersion.size() + " sources");
	}

	private static Path download(String id, String url, String sha1) throws Exception {
		Path jar = JARS.resolve(id + ".jar");
		if (!Files.exists(jar) || !sha1(Files.readAllBytes(jar)).equals(sha1)) {
			System.out.println("Downloading Minecraft " + id);
			Files.createDirectories(JARS);
			Path part = JARS.resolve(id + ".part");
			Files.write(part, read(url));
			if (!sha1(Files.readAllBytes(part)).equals(sha1)) throw new IOException("Bad download of " + url);
			Files.move(part, jar, StandardCopyOption.REPLACE_EXISTING);
		}
		return jar;
	}

	private static Map<String, Entry> readCentralDirectory(RandomAccessFile file) throws IOException {
		int tailSize = (int) Math.min(file.length(), 65557);
		ByteBuffer tail = read(file, file.length() - tailSize, tailSize);
		int end = tailSize - 22;
		while (tail.getInt(end) != 0x06054b50) end--;
		ByteBuffer dir = read(file, tail.getInt(end + 16) & 0xFFFFFFFFL, tail.getInt(end + 12));

		Map<String, Entry> entries = new HashMap<>();
		for (int pos = 0; pos + 46 <= dir.capacity() && dir.getInt(pos) == 0x02014b50; ) {
			int nameLength = dir.getShort(pos + 28) & 0xFFFF;
			String name = new String(dir.array(), pos + 46, nameLength, StandardCharsets.UTF_8);
			entries.put(name, new Entry(dir.getInt(pos + 42) & 0xFFFFFFFFL, dir.getInt(pos + 20), dir.getInt(pos + 24), dir.getShort(pos + 10)));
			pos += 46 + nameLength + (dir.getShort(pos + 30) & 0xFFFF) + (dir.getShort(pos + 32) & 0xFFFF);
		}
		return entries;
	}

	private static ByteBuffer read(RandomAccessFile file, long offset, int length) throws IOException {
		byte[] data = new byte[length];
		file.seek(offset);
		file.readFully(data);
		return ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN);
	}

	private static byte[] read(String url) throws IOException {
		try (InputStream in = URI.create(url).toURL().openStream()) {
			return in.readAllBytes();
		}
	}

	private static String find(String text, String regex) {
		Matcher matcher = Pattern.compile(regex, Pattern.DOTALL).matcher(text);
		if (!matcher.find()) throw new IllegalStateException("Nothing matches " + regex);
		return matcher.group(1);
	}

	private static String sha1(byte[] data) throws Exception {
		return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(data));
	}
}
