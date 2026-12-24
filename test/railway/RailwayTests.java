package railway;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.List;

public class RailwayTests {

	private interface Action {
		void run() throws Exception;
	}

	private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-24T10:00:00Z"), ZoneId.of("UTC"));
	private static final LocalDate TODAY = LocalDate.of(2026, 12, 24);
	private static final LocalDate TOMORROW = TODAY.plusDays(1);

	private static int passed = 0;
	private static int failed = 0;

	public static void main(String[] args) throws Exception {
		registrationAndLogin();
		persistenceSurvivesRestart();
		overbookingIsBlocked();
		cancellingFreesTheSeat();
		cancellationRules();
		journeyDateRules();
		seatsAreTrackedPerDate();
		adminRules();
		validatorRules();
		passwordHashing();
		corruptDataIsReported();

		System.out.println("\n" + passed + " passed, " + failed + " failed");
		if (failed > 0) {
			System.exit(1);
		}
	}

	private static RailwaySystem newSystem(Path dir) throws Exception {
		return new RailwaySystem(new DataStore(dir), CLOCK);
	}

	private static Path tempDir() throws IOException {
		return Files.createTempDirectory("rrs-test");
	}

	private static void check(boolean condition, String label) {
		if (condition) {
			passed++;
			System.out.println("PASS  " + label);
		} else {
			failed++;
			System.out.println("FAIL  " + label);
		}
	}

	private static void expectFailure(String label, String expectedFragment, Action action) {
		try {
			action.run();
			check(false, label + " (no exception thrown)");
		} catch (RailwayException e) {
			boolean matches = e.getMessage().contains(expectedFragment);
			check(matches, label + (matches ? "" : " (message was: " + e.getMessage() + ")"));
		} catch (Exception e) {
			check(false, label + " (unexpected " + e + ")");
		}
	}

	private static Passenger register(RailwaySystem system, String phone) throws Exception {
		return system.registerPassenger("Test User", phone, "test@example.com", "secret1");
	}

	private static void registrationAndLogin() throws Exception {
		final RailwaySystem system = newSystem(tempDir());
		Passenger p = register(system, "9876543210");
		check(p.getId().equals("P001"), "first passenger gets ID P001");
		check(system.loginPassenger("p001", "secret1") == p, "login works with correct password, ID is case-insensitive");
		expectFailure("wrong password is rejected", "Invalid ID or password", new Action() {
			public void run() throws Exception { system.loginPassenger("P001", "wrong"); }
		});
		expectFailure("unknown ID gives the same message", "Invalid ID or password", new Action() {
			public void run() throws Exception { system.loginPassenger("P999", "secret1"); }
		});
		expectFailure("duplicate phone number is rejected", "already registered", new Action() {
			public void run() throws Exception { register(system, "9876543210"); }
		});
		check(system.loginAdmin("A001", "admin123") != null, "default admin can log in");
		check(system.wasDefaultAdminCreated(), "default admin is reported on first run");
	}

	private static void persistenceSurvivesRestart() throws Exception {
		Path dir = tempDir();
		RailwaySystem first = newSystem(dir);
		Passenger p = register(first, "9876543210");
		Ticket t = first.bookTicket(p, "TR002", TOMORROW, 7);

		RailwaySystem second = newSystem(dir);
		Passenger again = second.loginPassenger("P001", "secret1");
		check(again.getTickets().size() == 1, "ticket is still there after restart");
		check(again.getTickets().get(0).getTicketID().equals(t.getTicketID()), "ticket ID is unchanged after restart");
		check(!second.findTrain("TR002").isSeatFree(TOMORROW, 7), "booked seat is still taken after restart");
		check(!second.wasDefaultAdminCreated(), "default admin is not recreated on second start");
		check(second.listTrains().size() == 3, "seed trains are not duplicated on second start");
		String passwordFile = new String(Files.readAllBytes(dir.resolve("passengers.txt")), StandardCharsets.UTF_8);
		check(!passwordFile.contains("secret1"), "password is not stored in plain text");
	}

	private static void overbookingIsBlocked() throws Exception {
		final RailwaySystem system = newSystem(tempDir());
		final Passenger p = register(system, "9876543210");
		final Train tiny = system.addTrain("Tiny Express", "Alpha", "Beta",
				LocalTime.of(18, 0), LocalTime.of(22, 0), 2, 100);
		system.bookTicket(p, tiny.getTrainID(), TOMORROW, 1);
		expectFailure("same seat cannot be sold twice", "already booked", new Action() {
			public void run() throws Exception { system.bookTicket(p, tiny.getTrainID(), TOMORROW, 1); }
		});
		system.bookTicket(p, tiny.getTrainID(), TOMORROW, 2);
		check(tiny.availableSeats(TOMORROW) == 0, "train shows zero free seats when full");
		check(system.searchTrains("Alpha", "Beta", TOMORROW).isEmpty(), "full train is hidden from search");
		expectFailure("seat above capacity is rejected", "between 1 and 2", new Action() {
			public void run() throws Exception { system.bookTicket(p, tiny.getTrainID(), TOMORROW, 3); }
		});
		expectFailure("seat zero is rejected", "between 1 and 2", new Action() {
			public void run() throws Exception { system.bookTicket(p, tiny.getTrainID(), TOMORROW, 0); }
		});
		check(p.getTickets().size() == 2, "failed bookings do not create tickets");
	}

	private static void cancellingFreesTheSeat() throws Exception {
		RailwaySystem system = newSystem(tempDir());
		Passenger p = register(system, "9876543210");
		Train train = system.findTrain("TR002");
		Ticket t = system.bookTicket(p, "TR002", TOMORROW, 5);
		check(train.availableSeats(TOMORROW) == 39, "booking reduces free seats");
		system.cancelTicket(p, t.getTicketID());
		check(train.availableSeats(TOMORROW) == 40, "cancelling restores the free seat");
		check(train.isSeatFree(TOMORROW, 5), "cancelled seat can be booked again");
		Ticket again = system.bookTicket(p, "TR002", TOMORROW, 5);
		check(again.getStatus() == BookingStatus.CONFIRMED, "rebooking the freed seat works");
	}

	private static void cancellationRules() throws Exception {
		final RailwaySystem system = newSystem(tempDir());
		final Passenger owner = register(system, "9876543210");
		final Passenger other = register(system, "9123456780");
		final Ticket t = system.bookTicket(owner, "TR002", TOMORROW, 3);
		expectFailure("another passenger cannot cancel my ticket", "not found in your bookings", new Action() {
			public void run() throws Exception { system.cancelTicket(other, t.getTicketID()); }
		});
		system.cancelTicket(owner, t.getTicketID());
		expectFailure("cancelling twice is rejected", "already cancelled", new Action() {
			public void run() throws Exception { system.cancelTicket(owner, t.getTicketID()); }
		});
		final Ticket evening = system.bookTicket(owner, "TR002", TODAY, 9);
		check(evening.getStatus() == BookingStatus.CONFIRMED, "a train departing later today can be booked");
		system.updateSchedule("TR002", LocalTime.of(9, 0), LocalTime.of(20, 0));
		check(evening.getDepartureTime().equals(LocalTime.of(21, 15)), "existing ticket keeps its booked departure time");
		expectFailure("unknown ticket ID is rejected", "not found", new Action() {
			public void run() throws Exception { system.cancelTicket(owner, "TKT99999"); }
		});
	}

	private static void journeyDateRules() throws Exception {
		final RailwaySystem system = newSystem(tempDir());
		final Passenger p = register(system, "9876543210");
		expectFailure("past date is rejected", "past", new Action() {
			public void run() throws Exception { system.bookTicket(p, "TR002", TODAY.minusDays(1), 1); }
		});
		expectFailure("train that already left today is rejected", "already departed", new Action() {
			public void run() throws Exception { system.bookTicket(p, "TR001", TODAY, 1); }
		});
		expectFailure("date beyond the booking window is rejected", "days in advance", new Action() {
			public void run() throws Exception { system.bookTicket(p, "TR002", TODAY.plusDays(61), 1); }
		});
		check(system.bookTicket(p, "TR002", TODAY.plusDays(60), 1) != null, "last day of the booking window is allowed");
		List<Train> today = system.searchTrains("Chennai", "Mumbai", TODAY);
		check(today.size() == 1 && today.get(0).getTrainID().equals("TR002"), "search today hides trains that already left");
		List<Train> tomorrow = system.searchTrains("chennai", " MUMBAI ", TOMORROW);
		check(tomorrow.size() == 2 && tomorrow.get(0).getTrainID().equals("TR001"), "search is case-insensitive and sorted by departure");
	}

	private static void seatsAreTrackedPerDate() throws Exception {
		RailwaySystem system = newSystem(tempDir());
		Passenger p = register(system, "9876543210");
		system.bookTicket(p, "TR002", TOMORROW, 4);
		check(system.findTrain("TR002").isSeatFree(TOMORROW.plusDays(1), 4), "the same seat is free on another date");
		check(system.bookTicket(p, "TR002", TOMORROW.plusDays(1), 4) != null, "booking that seat on another date works");
		check(system.bookingsFor("TR002", TOMORROW).size() == 1, "bookings are listed per date");
	}

	private static void adminRules() throws Exception {
		Path dir = tempDir();
		final RailwaySystem system = newSystem(dir);
		Passenger p = register(system, "9876543210");
		final Train train = system.addTrain("Night Rider", "Pune", "Goa",
				LocalTime.of(22, 0), LocalTime.of(6, 30), 20, 700);
		check(train.getTrainID().equals("TR004"), "new train gets the next ID");
		Ticket t = system.bookTicket(p, train.getTrainID(), TOMORROW, 15);

		expectFailure("train with upcoming bookings cannot be deleted", "upcoming bookings", new Action() {
			public void run() throws Exception { system.deleteTrain(train.getTrainID()); }
		});
		expectFailure("seats cannot drop below a booked seat", "Seats cannot be reduced below 15", new Action() {
			public void run() throws Exception {
				system.updateTrainDetails(train.getTrainID(), "Night Rider", "Pune", "Goa", 10, 700);
			}
		});
		expectFailure("route cannot change with upcoming bookings", "route cannot change", new Action() {
			public void run() throws Exception {
				system.updateTrainDetails(train.getTrainID(), "Night Rider", "Pune", "Mumbai", 20, 700);
			}
		});
		check(system.updateTrainDetails(train.getTrainID(), "Night Rider Plus", "Pune", "Goa", 30, 750)
				.getTotalSeats() == 30, "name, seats and fare can be updated");
		expectFailure("source and destination must differ", "different", new Action() {
			public void run() throws Exception {
				system.addTrain("Loop", "Pune", "pune", LocalTime.of(8, 0), LocalTime.of(9, 0), 10, 100);
			}
		});
		expectFailure("equal departure and arrival is rejected", "must be different", new Action() {
			public void run() throws Exception {
				system.addTrain("Still", "A", "B", LocalTime.of(8, 0), LocalTime.of(8, 0), 10, 100);
			}
		});
		expectFailure("zero fare is rejected", "Fare must be greater than 0", new Action() {
			public void run() throws Exception {
				system.addTrain("Free", "A", "B", LocalTime.of(8, 0), LocalTime.of(9, 0), 10, 0);
			}
		});
		system.cancelTicket(p, t.getTicketID());
		system.deleteTrain(train.getTrainID());
		check(system.listTrains().size() == 3, "train can be deleted once its bookings are cancelled");
		check(p.getTickets().size() == 1, "passenger keeps the history of a deleted train");

		RailwaySystem reloaded = newSystem(dir);
		check(reloaded != null, "data with a ticket for a deleted train still loads");
	}

	private static void validatorRules() {
		for (final String[] bad : new String[][] {
				{ "name with digits", "Name", "R2D2" },
				{ "pipe in a name", "Name", "Ann|Lee" },
				{ "short phone", "Phone", "12345" },
				{ "phone with letters", "Phone", "98765abcde" },
				{ "email without domain", "Email", "user@host" },
				{ "short password", "Password", "abc" } }) {
			expectFailure("rejects " + bad[0], "", new Action() {
				public void run() throws Exception {
					if (bad[1].equals("Name")) Validator.name(bad[2]);
					else if (bad[1].equals("Phone")) Validator.phone(bad[2]);
					else if (bad[1].equals("Email")) Validator.email(bad[2]);
					else Validator.password(bad[2]);
				}
			});
		}
		try {
			check(Validator.name("  Mary-Anne O'Neil ").equals("Mary-Anne O'Neil"), "valid name is trimmed and accepted");
			check(Validator.phone("9876543210").equals("9876543210"), "valid phone is accepted");
			check(Validator.email("a.b@c.in").equals("a.b@c.in"), "valid email is accepted");
		} catch (RailwayException e) {
			check(false, "valid inputs were rejected: " + e.getMessage());
		}
	}

	private static void passwordHashing() {
		String saltA = PasswordHasher.newSalt();
		String saltB = PasswordHasher.newSalt();
		String hash = PasswordHasher.hash(saltA, "secret1");
		check(PasswordHasher.matches(saltA, hash, "secret1"), "hash verifies the right password");
		check(!PasswordHasher.matches(saltA, hash, "Secret1"), "hash rejects a wrong password");
		check(!hash.equals(PasswordHasher.hash(saltB, "secret1")), "different salts give different hashes");
	}

	private static void corruptDataIsReported() throws Exception {
		final Path dir = tempDir();
		newSystem(dir);
		Files.write(dir.resolve("trains.txt"), Arrays.asList("TR001|only|three"), StandardCharsets.UTF_8);
		expectFailure("corrupt train file gives a clear error", "Corrupt train record", new Action() {
			public void run() throws Exception { newSystem(dir); }
		});
	}

}
