package ca.noxid.lab.tile;

import ca.noxid.lab.EditorApp;
import com.carrotlord.string.StrTools;

import java.awt.*;
import java.io.File;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Scanner;

public class TypeConfig {

	private static Map<Integer, TypeConfig> linetypeMap = new HashMap<>();
	public final int id;
	public final String typeName;
	public final LINE_MODE linemode;
	public final Color topColour;
	public final Color bottomColour;
	TypeConfig(int num, String mode, String nam, String c1, String c2) {
		id = num;
		typeName = nam;
		topColour = Color.decode(c1);
		bottomColour = Color.decode(c2);
		if ("poly".equals(mode)) {
			linemode = LINE_MODE.POLYLINE;
		} else {
			linemode = LINE_MODE.SEGMENT;
		}
	}

	private static Map<Integer, TypeConfig> initLinetypes(File dataDir) {

		HashMap<Integer, TypeConfig> rv = new HashMap<>();
		rv.put(1, new TypeConfig(1, "Solid", "line", "0x0", "0xFF0000"));

		File configDir = new File(dataDir, ".miserysmagica");
		File lineConfigFile = new File(configDir, "linetypes.txt");

		configDir.mkdirs();

		if (!lineConfigFile.exists()) {
			try (InputStream in = TypeConfig.class.getResourceAsStream(
					"/ca/noxid/lab/rsrc/default_linetypes.txt")) {
				if (in != null) {
					Files.copy(in, lineConfigFile.toPath());
				}
			} catch (IOException e) {
				e.printStackTrace();
			}
		}

		try (Scanner sc = new Scanner(lineConfigFile)) {
			while (sc.hasNextLine()) {
				String line = sc.nextLine().trim();

				if (line.isEmpty()) {
					continue;
				}

				String[] tokens = line.split("\\s+");

				if (tokens.length < 5) {
					continue;
				}

				try {
					int id = Integer.parseInt(tokens[0]);
					rv.put(id, new TypeConfig(
							id, tokens[1], tokens[2], tokens[3], tokens[4]
					));
				} catch (NumberFormatException err) {
				}
			}
		} catch (FileNotFoundException e) {
			System.err.println("Could not find linetypes.txt");
		}
		return rv;
	}

	public static void loadLinetypes(File dataDir) {

		linetypeMap = initLinetypes(dataDir);
	}

	public static TypeConfig getType(int id) {
		return linetypeMap.get(id);
	}

	public static TypeConfig[] getTypes() {
		Collection<TypeConfig> values = linetypeMap.values();
		return values.toArray(new TypeConfig[values.size()]);
	}

	public String toString() {
		return id + " - " + typeName;
	}

	public enum LINE_MODE {
		SEGMENT, POLYLINE
	}
}