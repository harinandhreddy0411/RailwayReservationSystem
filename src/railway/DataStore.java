package railway;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

public class DataStore {

	private final Path directory;

	public DataStore(Path directory) {
		this.directory = directory;
	}

	public boolean exists(String fileName) {
		return Files.exists(directory.resolve(fileName));
	}

	public List<String[]> read(String fileName) throws RailwayException {
		List<String[]> rows = new ArrayList<String[]>();
		Path file = directory.resolve(fileName);
		if (!Files.exists(file)) {
			return rows;
		}
		try {
			for (String line : Files.readAllLines(file, StandardCharsets.UTF_8)) {
				if (!line.trim().isEmpty()) {
					rows.add(line.split("\\|", -1));
				}
			}
		} catch (IOException e) {
			throw new RailwayException("Could not read " + file + ": " + e.getMessage(), e);
		}
		return rows;
	}

	public void write(String fileName, List<String[]> rows) throws RailwayException {
		Path target = directory.resolve(fileName);
		Path temp = directory.resolve(fileName + ".tmp");
		List<String> lines = new ArrayList<String>();
		for (String[] row : rows) {
			lines.add(String.join("|", row));
		}
		try {
			Files.createDirectories(directory);
			Files.write(temp, lines, StandardCharsets.UTF_8);
			try {
				Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
			} catch (AtomicMoveNotSupportedException e) {
				Files.move(temp, target, StandardCopyOption.REPLACE_EXISTING);
			}
		} catch (IOException e) {
			throw new RailwayException("Could not save " + target + ": " + e.getMessage(), e);
		}
	}

}
