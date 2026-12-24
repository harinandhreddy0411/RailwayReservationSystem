package railway;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Paths;
import java.time.Clock;

public class Main {

	public static void main(String[] args) {
		String directory = args.length > 0 ? args[0] : "data";
		try {
			RailwaySystem system = new RailwaySystem(
					new DataStore(Paths.get(directory)), Clock.systemDefaultZone());
			BufferedReader in = new BufferedReader(
					new InputStreamReader(System.in, StandardCharsets.UTF_8));
			new ConsoleApp(system, in).run();
		} catch (RailwayException e) {
			System.err.println("Could not start: " + e.getMessage());
			System.exit(1);
		}
	}

}
