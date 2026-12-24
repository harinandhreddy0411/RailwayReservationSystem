package railway;

import java.io.BufferedReader;
import java.io.Console;
import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;

public class ConsoleApp {

	private interface Check {
		String apply(String value) throws RailwayException;
	}

	private static class InputEnded extends RuntimeException {
		private static final long serialVersionUID = 1L;
	}

	private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

	private final RailwaySystem system;
	private final BufferedReader in;

	public ConsoleApp(RailwaySystem system, BufferedReader in) {
		this.system = system;
		this.in     = in;
	}

	public void run() {
		System.out.println("=== Railway Reservation System ===");
		if (system.wasDefaultAdminCreated()) {
			System.out.println("First run: default admin created. ID: " + RailwaySystem.DEFAULT_ADMIN_ID
					+ "  Password: " + RailwaySystem.DEFAULT_ADMIN_PASSWORD);
		}
		try {
			mainMenu();
		} catch (InputEnded e) {
			System.out.println("\nInput ended. Goodbye.");
		}
	}

	private void mainMenu() {
		while (true) {
			System.out.println("\n1. Passenger login");
			System.out.println("2. Register as a passenger");
			System.out.println("3. Admin login");
			System.out.println("0. Exit");
			switch (askLine("Choose")) {
				case "1": passengerLogin(); break;
				case "2": registerPassenger(); break;
				case "3": adminLogin(); break;
				case "0": System.out.println("Goodbye."); return;
				default:  System.out.println("Invalid choice.");
			}
		}
	}

	private void registerPassenger() {
		System.out.println("\n--- Register ---");
		String name     = askValid("Full name", new Check() {
			public String apply(String v) throws RailwayException { return Validator.name(v); }
		});
		String phone    = askValid("Phone number (10 digits)", new Check() {
			public String apply(String v) throws RailwayException { return Validator.phone(v); }
		});
		String email    = askValid("Email", new Check() {
			public String apply(String v) throws RailwayException { return Validator.email(v); }
		});
		String password = askNewPassword();
		try {
			Passenger p = system.registerPassenger(name, phone, email, password);
			System.out.println("Registered. Your Passenger ID is " + p.getId() + ". Use it to log in.");
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void passengerLogin() {
		String id       = askLine("Passenger ID");
		String password = askPassword("Password");
		Passenger passenger;
		try {
			passenger = system.loginPassenger(id, password);
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
			return;
		}
		System.out.println("Login successful. Welcome, " + passenger.getName());
		passengerMenu(passenger);
	}

	private void adminLogin() {
		String id       = askLine("Admin ID");
		String password = askPassword("Password");
		Admin admin;
		try {
			admin = system.loginAdmin(id, password);
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
			return;
		}
		System.out.println("Admin login successful. Welcome, " + admin.getName());
		adminMenu();
	}

	private void passengerMenu(Passenger passenger) {
		while (true) {
			System.out.println("\n--- Passenger menu ---");
			System.out.println("1. Search trains and book a ticket");
			System.out.println("2. My tickets");
			System.out.println("3. Cancel a ticket");
			System.out.println("0. Logout");
			switch (askLine("Choose")) {
				case "1": searchAndBook(passenger); break;
				case "2": showMyTickets(passenger); break;
				case "3": cancelTicket(passenger); break;
				case "0": System.out.println("Logged out."); return;
				default:  System.out.println("Invalid choice.");
			}
		}
	}

	private void searchAndBook(Passenger passenger) {
		String source = askValid("From (station)", new Check() {
			public String apply(String v) throws RailwayException { return Validator.station(v); }
		});
		String destination = askValid("To (station)", new Check() {
			public String apply(String v) throws RailwayException { return Validator.station(v); }
		});
		LocalDate date = askDate("Journey date (yyyy-MM-dd)");

		List<Train> results;
		try {
			results = system.searchTrains(source, destination, date);
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
			return;
		}
		if (results.isEmpty()) {
			System.out.println("No trains with free seats found for that route and date.");
			return;
		}
		printTrains(results, date);

		String trainId = askLine("Train ID to book (blank to go back)");
		if (trainId.isEmpty()) {
			return;
		}
		Train chosen = null;
		for (Train t : results) {
			if (t.getTrainID().equalsIgnoreCase(trainId)) {
				chosen = t;
			}
		}
		if (chosen == null) {
			System.out.println("Pick a train ID from the list above.");
			return;
		}

		printSeatMap(chosen, date);
		int seat = askInt("Seat number (0 to go back)");
		if (seat == 0) {
			return;
		}
		if (!chosen.isSeatFree(date, seat)) {
			System.out.println("Seat " + seat + " is not available. Choose a free seat from the map.");
			return;
		}
		String answer = askLine("Book seat " + seat + " on " + chosen.getTrainName()
				+ " for Rs." + String.format("%.2f", chosen.getFarePerSeat()) + "? (y/n)");
		if (!answer.equalsIgnoreCase("y")) {
			System.out.println("Booking cancelled.");
			return;
		}
		try {
			Ticket ticket = system.bookTicket(passenger, chosen.getTrainID(), date, seat);
			System.out.println("\nBooking confirmed.");
			ticket.display(system.now());
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void showMyTickets(Passenger passenger) {
		List<Ticket> tickets = new ArrayList<Ticket>(passenger.getTickets());
		if (tickets.isEmpty()) {
			System.out.println("You have no tickets yet.");
			return;
		}
		Collections.sort(tickets, new Comparator<Ticket>() {
			@Override
			public int compare(Ticket a, Ticket b) {
				return a.getDepartureDateTime().compareTo(b.getDepartureDateTime());
			}
		});
		printTickets(tickets);
	}

	private void cancelTicket(Passenger passenger) {
		List<Ticket> active = new ArrayList<Ticket>();
		for (Ticket t : passenger.getTickets()) {
			if (t.isActive(system.now())) {
				active.add(t);
			}
		}
		if (active.isEmpty()) {
			System.out.println("You have no upcoming confirmed tickets to cancel.");
			return;
		}
		printTickets(active);
		String ticketId = askLine("Ticket ID to cancel (blank to go back)");
		if (ticketId.isEmpty()) {
			return;
		}
		String answer = askLine("Cancel ticket " + ticketId.toUpperCase() + "? (y/n)");
		if (!answer.equalsIgnoreCase("y")) {
			System.out.println("Nothing was cancelled.");
			return;
		}
		try {
			Ticket ticket = system.cancelTicket(passenger, ticketId);
			System.out.println("Ticket " + ticket.getTicketID() + " cancelled. Seat "
					+ ticket.getSeatNumber() + " is available again.");
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void adminMenu() {
		while (true) {
			System.out.println("\n--- Admin menu ---");
			System.out.println("1. List trains");
			System.out.println("2. Add a train");
			System.out.println("3. Update train details");
			System.out.println("4. Update a train's schedule");
			System.out.println("5. Delete a train");
			System.out.println("6. View bookings for a train and date");
			System.out.println("0. Logout");
			switch (askLine("Choose")) {
				case "1": listTrains(); break;
				case "2": addTrain(); break;
				case "3": updateTrain(); break;
				case "4": updateSchedule(); break;
				case "5": deleteTrain(); break;
				case "6": viewBookings(); break;
				case "0": System.out.println("Logged out."); return;
				default:  System.out.println("Invalid choice.");
			}
		}
	}

	private void listTrains() {
		List<Train> trains = system.listTrains();
		if (trains.isEmpty()) {
			System.out.println("There are no trains yet.");
			return;
		}
		System.out.printf("%-7s %-22s %-14s %-14s %-6s %-6s %5s %10s%n",
				"ID", "Train", "From", "To", "Dep", "Arr", "Seats", "Fare (Rs)");
		for (Train t : trains) {
			System.out.printf("%-7s %-22s %-14s %-14s %-6s %-6s %5d %10.2f%n",
					t.getTrainID(), t.getTrainName(), t.getSourceStation(), t.getDestination(),
					t.getDepartureTime(), t.getArrivalTime(), t.getTotalSeats(), t.getFarePerSeat());
		}
	}

	private void addTrain() {
		String name = askValid("Train name", new Check() {
			public String apply(String v) throws RailwayException { return Validator.trainName(v); }
		});
		String source = askValid("Source station", new Check() {
			public String apply(String v) throws RailwayException { return Validator.station(v); }
		});
		String destination = askValid("Destination station", new Check() {
			public String apply(String v) throws RailwayException { return Validator.station(v); }
		});
		LocalTime departure = askTime("Departure time (HH:mm)");
		LocalTime arrival   = askTime("Arrival time (HH:mm)");
		int seats           = askInt("Total seats");
		double fare         = askDouble("Fare per seat (Rs)");
		try {
			Train t = system.addTrain(name, source, destination, departure, arrival, seats, fare);
			System.out.println("Train added: " + t.getSchedule());
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void updateTrain() {
		Train train = askTrain();
		if (train == null) {
			return;
		}
		System.out.println("Press Enter to keep the current value.");
		String name        = askKeep("Train name", train.getTrainName());
		String source      = askKeep("Source station", train.getSourceStation());
		String destination = askKeep("Destination station", train.getDestination());
		int seats;
		double fare;
		try {
			seats = Integer.parseInt(askKeep("Total seats", String.valueOf(train.getTotalSeats())));
			fare  = Double.parseDouble(askKeep("Fare per seat (Rs)", String.valueOf(train.getFarePerSeat())));
		} catch (NumberFormatException e) {
			System.out.println("Seats and fare must be numbers. Nothing was changed.");
			return;
		}
		try {
			Train t = system.updateTrainDetails(train.getTrainID(), name, source, destination, seats, fare);
			System.out.println("Train updated: " + t.getSchedule());
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void updateSchedule() {
		Train train = askTrain();
		if (train == null) {
			return;
		}
		System.out.println("Current schedule: " + train.getDepartureTime() + " to " + train.getArrivalTime());
		LocalTime departure = askTime("New departure time (HH:mm)");
		LocalTime arrival   = askTime("New arrival time (HH:mm)");
		try {
			Train t = system.updateSchedule(train.getTrainID(), departure, arrival);
			System.out.println("Schedule updated. Existing tickets keep the times they were booked with.");
			System.out.println(t.getSchedule());
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void deleteTrain() {
		Train train = askTrain();
		if (train == null) {
			return;
		}
		String answer = askLine("Delete " + train.getTrainID() + " " + train.getTrainName() + "? (y/n)");
		if (!answer.equalsIgnoreCase("y")) {
			System.out.println("Nothing was deleted.");
			return;
		}
		try {
			system.deleteTrain(train.getTrainID());
			System.out.println("Train " + train.getTrainID() + " deleted.");
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private void viewBookings() {
		Train train = askTrain();
		if (train == null) {
			return;
		}
		LocalDate date = askDate("Journey date (yyyy-MM-dd)");
		try {
			List<Ticket> bookings = system.bookingsFor(train.getTrainID(), date);
			System.out.println(train.getTrainName() + " on " + date + ": "
					+ bookings.size() + " of " + train.getTotalSeats() + " seats booked.");
			if (!bookings.isEmpty()) {
				System.out.printf("%-6s %-10s %-10s %10s%n", "Seat", "Passenger", "Ticket", "Fare (Rs)");
				for (Ticket t : bookings) {
					System.out.printf("%-6d %-10s %-10s %10.2f%n",
							t.getSeatNumber(), t.getPassengerID(), t.getTicketID(), t.getFare());
				}
			}
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
		}
	}

	private Train askTrain() {
		listTrains();
		String id = askLine("Train ID (blank to go back)");
		if (id.isEmpty()) {
			return null;
		}
		try {
			return system.findTrain(id);
		} catch (RailwayException e) {
			System.out.println(e.getMessage());
			return null;
		}
	}

	private void printTrains(List<Train> trains, LocalDate date) {
		System.out.printf("%n%-7s %-22s %-6s %-6s %10s %10s%n",
				"ID", "Train", "Dep", "Arr", "Free seats", "Fare (Rs)");
		for (Train t : trains) {
			System.out.printf("%-7s %-22s %-6s %-6s %10d %10.2f%n",
					t.getTrainID(), t.getTrainName(), t.getDepartureTime(), t.getArrivalTime(),
					t.availableSeats(date), t.getFarePerSeat());
		}
	}

	private void printSeatMap(Train train, LocalDate date) {
		Set<Integer> booked = train.bookedSeats(date);
		int total = train.getTotalSeats();
		int width = String.valueOf(total).length();
		System.out.println("\nSeat map for " + train.getTrainName() + " on " + date + "  (XX = booked)");
		StringBuilder row = new StringBuilder();
		for (int seat = 1; seat <= total; seat++) {
			if (booked.contains(seat)) {
				for (int i = 0; i < width; i++) {
					row.append('X');
				}
			} else {
				row.append(String.format("%0" + width + "d", seat));
			}
			row.append(seat % 8 == 0 ? "" : (seat % 4 == 0 ? "   " : " "));
			if (seat % 8 == 0 || seat == total) {
				System.out.println(row.toString().trim());
				row.setLength(0);
			}
		}
	}

	private void printTickets(List<Ticket> tickets) {
		LocalDateTime now = system.now();
		System.out.printf("%n%-10s %-18s %-26s %-11s %-6s %-5s %9s %-10s%n",
				"Ticket", "Train", "Route", "Date", "Dep", "Seat", "Fare", "Status");
		for (Ticket t : tickets) {
			System.out.printf("%-10s %-18s %-26s %-11s %-6s %-5d %9.2f %-10s%n",
					t.getTicketID(), t.getTrainName(),
					t.getSourceStation() + " to " + t.getDestination(),
					t.getJourneyDate(), t.getDepartureTime(), t.getSeatNumber(),
					t.getFare(), t.getStatusLabel(now));
		}
	}

	private String askLine(String prompt) {
		System.out.print(prompt + ": ");
		System.out.flush();
		try {
			String line = in.readLine();
			if (line == null) {
				throw new InputEnded();
			}
			return line.trim();
		} catch (IOException e) {
			throw new InputEnded();
		}
	}

	private String askKeep(String prompt, String current) {
		String value = askLine(prompt + " [" + current + "]");
		return value.isEmpty() ? current : value;
	}

	private String askPassword(String prompt) {
		Console console = System.console();
		if (console == null) {
			return askLine(prompt);
		}
		char[] chars = console.readPassword("%s: ", prompt);
		if (chars == null) {
			throw new InputEnded();
		}
		return new String(chars);
	}

	private String askNewPassword() {
		while (true) {
			String password = askPassword("Password (at least 6 characters)");
			try {
				Validator.password(password);
			} catch (RailwayException e) {
				System.out.println(e.getMessage());
				continue;
			}
			if (password.equals(askPassword("Confirm password"))) {
				return password;
			}
			System.out.println("Passwords do not match.");
		}
	}

	private String askValid(String prompt, Check check) {
		while (true) {
			try {
				return check.apply(askLine(prompt));
			} catch (RailwayException e) {
				System.out.println(e.getMessage());
			}
		}
	}

	private LocalDate askDate(String prompt) {
		while (true) {
			try {
				return LocalDate.parse(askLine(prompt));
			} catch (DateTimeParseException e) {
				System.out.println("Use the format yyyy-MM-dd, for example 2027-01-15.");
			}
		}
	}

	private LocalTime askTime(String prompt) {
		while (true) {
			try {
				return LocalTime.parse(askLine(prompt), TIME_FORMAT);
			} catch (DateTimeParseException e) {
				System.out.println("Use the 24-hour format HH:mm, for example 06:30.");
			}
		}
	}

	private int askInt(String prompt) {
		while (true) {
			try {
				return Integer.parseInt(askLine(prompt));
			} catch (NumberFormatException e) {
				System.out.println("Enter a whole number.");
			}
		}
	}

	private double askDouble(String prompt) {
		while (true) {
			try {
				return Double.parseDouble(askLine(prompt));
			} catch (NumberFormatException e) {
				System.out.println("Enter a number.");
			}
		}
	}

}
