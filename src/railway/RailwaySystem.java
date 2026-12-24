package railway;

import java.time.Clock;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class RailwaySystem {

	public static final int MAX_ADVANCE_DAYS = 60;
	public static final int MAX_SEATS = 500;
	public static final double MAX_FARE = 100000;

	private static final String TRAINS_FILE     = "trains.txt";
	private static final String PASSENGERS_FILE = "passengers.txt";
	private static final String ADMINS_FILE     = "admins.txt";
	private static final String TICKETS_FILE    = "tickets.txt";

	public static final String DEFAULT_ADMIN_ID       = "A001";
	public static final String DEFAULT_ADMIN_PASSWORD = "admin123";

	private final DataStore store;
	private final Clock clock;

	private final Map<String, Passenger> passengers = new LinkedHashMap<String, Passenger>();
	private final Map<String, Admin> admins         = new LinkedHashMap<String, Admin>();
	private final Map<String, Train> trains         = new LinkedHashMap<String, Train>();
	private final List<Ticket> tickets              = new ArrayList<Ticket>();

	private boolean defaultAdminCreated;

	public RailwaySystem(DataStore store, Clock clock) throws RailwayException {
		this.store = store;
		this.clock = clock;
		load();
		bootstrap();
	}

	public LocalDateTime now() {
		return LocalDateTime.now(clock);
	}

	public boolean wasDefaultAdminCreated() {
		return defaultAdminCreated;
	}

	private void load() throws RailwayException {
		for (String[] row : store.read(TRAINS_FILE)) {
			Train t = Train.fromRecord(row);
			trains.put(t.getTrainID(), t);
		}
		for (String[] row : store.read(PASSENGERS_FILE)) {
			Passenger p = Passenger.fromRecord(row);
			passengers.put(p.getId(), p);
		}
		for (String[] row : store.read(ADMINS_FILE)) {
			Admin a = Admin.fromRecord(row);
			admins.put(a.getId(), a);
		}
		for (String[] row : store.read(TICKETS_FILE)) {
			Ticket t = Ticket.fromRecord(row);
			Passenger owner = passengers.get(t.getPassengerID());
			if (owner == null) {
				throw new RailwayException("Corrupt data: ticket " + t.getTicketID()
						+ " belongs to unknown passenger " + t.getPassengerID() + ".");
			}
			owner.addTicket(t);
			Train train = trains.get(t.getTrainID());
			if (train != null) {
				train.addTicket(t);
			}
			tickets.add(t);
		}
	}

	private void bootstrap() throws RailwayException {
		boolean seedTrains = !store.exists(TRAINS_FILE);
		if (admins.isEmpty()) {
			String salt = PasswordHasher.newSalt();
			Admin admin = new Admin(DEFAULT_ADMIN_ID, "System Admin", "", "admin@railway.com",
					salt, PasswordHasher.hash(salt, DEFAULT_ADMIN_PASSWORD));
			admins.put(admin.getId(), admin);
			defaultAdminCreated = true;
		}
		if (seedTrains) {
			addTrain("Rajdhani Express", "Chennai", "Mumbai",
					LocalTime.of(6, 0), LocalTime.of(20, 0), 40, 450);
			addTrain("Mumbai Mail", "Chennai", "Mumbai",
					LocalTime.of(21, 15), LocalTime.of(13, 40), 40, 520);
			addTrain("Shatabdi Express", "Delhi", "Bangalore",
					LocalTime.of(7, 0), LocalTime.of(22, 0), 30, 900);
		}
		if (defaultAdminCreated || seedTrains) {
			save();
		}
	}

	private void save() throws RailwayException {
		List<String[]> rows = new ArrayList<String[]>();
		for (Train t : trains.values()) {
			rows.add(t.toRecord());
		}
		store.write(TRAINS_FILE, rows);

		rows = new ArrayList<String[]>();
		for (Passenger p : passengers.values()) {
			rows.add(p.toRecord());
		}
		store.write(PASSENGERS_FILE, rows);

		rows = new ArrayList<String[]>();
		for (Admin a : admins.values()) {
			rows.add(a.toRecord());
		}
		store.write(ADMINS_FILE, rows);

		rows = new ArrayList<String[]>();
		for (Ticket t : tickets) {
			rows.add(t.toRecord());
		}
		store.write(TICKETS_FILE, rows);
	}

	private static String nextId(String prefix, Collection<String> ids, int width) {
		int max = 0;
		for (String id : ids) {
			if (id.startsWith(prefix)) {
				try {
					max = Math.max(max, Integer.parseInt(id.substring(prefix.length())));
				} catch (NumberFormatException ignored) {
					continue;
				}
			}
		}
		return prefix + String.format("%0" + width + "d", max + 1);
	}

	private static String normalizeId(String id) {
		return id == null ? "" : id.trim().toUpperCase();
	}

	public Passenger registerPassenger(String name, String phone, String email, String password)
			throws RailwayException {
		String cleanName  = Validator.name(name);
		String cleanPhone = Validator.phone(phone);
		String cleanEmail = Validator.email(email);
		Validator.password(password);
		for (Passenger p : passengers.values()) {
			if (p.getPhoneNumber().equals(cleanPhone)) {
				throw new RailwayException("A passenger with this phone number is already registered.");
			}
		}
		String salt = PasswordHasher.newSalt();
		Passenger passenger = new Passenger(nextId("P", passengers.keySet(), 3), cleanName,
				cleanPhone, cleanEmail, salt, PasswordHasher.hash(salt, password));
		passengers.put(passenger.getId(), passenger);
		save();
		return passenger;
	}

	public Passenger loginPassenger(String id, String password) throws RailwayException {
		Passenger passenger = passengers.get(normalizeId(id));
		if (passenger == null || !passenger.checkPassword(password)) {
			throw new RailwayException("Invalid ID or password.");
		}
		return passenger;
	}

	public Admin loginAdmin(String id, String password) throws RailwayException {
		Admin admin = admins.get(normalizeId(id));
		if (admin == null || !admin.checkPassword(password)) {
			throw new RailwayException("Invalid ID or password.");
		}
		return admin;
	}

	private void validateJourneyDate(LocalDate date) throws RailwayException {
		LocalDate today = now().toLocalDate();
		if (date.isBefore(today)) {
			throw new RailwayException("Journey date cannot be in the past.");
		}
		if (date.isAfter(today.plusDays(MAX_ADVANCE_DAYS))) {
			throw new RailwayException("Tickets can be booked at most " + MAX_ADVANCE_DAYS + " days in advance.");
		}
	}

	private Train requireTrain(String trainId) throws RailwayException {
		Train train = trains.get(normalizeId(trainId));
		if (train == null) {
			throw new RailwayException("Train " + trainId.trim() + " not found.");
		}
		return train;
	}

	public List<Train> searchTrains(String source, String destination, LocalDate date)
			throws RailwayException {
		validateJourneyDate(date);
		LocalDateTime now = now();
		List<Train> found = new ArrayList<Train>();
		for (Train t : trains.values()) {
			boolean departed = !LocalDateTime.of(date, t.getDepartureTime()).isAfter(now);
			if (t.connects(source, destination) && !departed && t.availableSeats(date) > 0) {
				found.add(t);
			}
		}
		Collections.sort(found, new Comparator<Train>() {
			@Override
			public int compare(Train a, Train b) {
				return a.getDepartureTime().compareTo(b.getDepartureTime());
			}
		});
		return found;
	}

	public Ticket bookTicket(Passenger passenger, String trainId, LocalDate date, int seat)
			throws RailwayException {
		Train train = requireTrain(trainId);
		validateJourneyDate(date);
		if (!LocalDateTime.of(date, train.getDepartureTime()).isAfter(now())) {
			throw new RailwayException("This train has already departed.");
		}
		if (seat < 1 || seat > train.getTotalSeats()) {
			throw new RailwayException("Seat number must be between 1 and " + train.getTotalSeats() + ".");
		}
		if (!train.isSeatFree(date, seat)) {
			throw new RailwayException("Seat " + seat + " is already booked on " + date + ".");
		}
		List<String> ticketIds = new ArrayList<String>();
		for (Ticket t : tickets) {
			ticketIds.add(t.getTicketID());
		}
		Ticket ticket = Ticket.issue(nextId("TKT", ticketIds, 5), passenger.getId(),
				train, date, seat, now());
		train.addTicket(ticket);
		passenger.addTicket(ticket);
		tickets.add(ticket);
		save();
		return ticket;
	}

	public Ticket cancelTicket(Passenger passenger, String ticketId) throws RailwayException {
		Ticket ticket = passenger.findTicket(ticketId);
		if (ticket == null) {
			throw new RailwayException("Ticket " + ticketId.trim() + " was not found in your bookings.");
		}
		if (ticket.getStatus() == BookingStatus.CANCELLED) {
			throw new RailwayException("Ticket " + ticket.getTicketID() + " is already cancelled.");
		}
		if (!ticket.getDepartureDateTime().isAfter(now())) {
			throw new RailwayException("The train has already departed, so this ticket cannot be cancelled.");
		}
		ticket.cancel();
		save();
		return ticket;
	}

	private void validateTrainFields(String name, String source, String destination,
			int seats, double fare) throws RailwayException {
		Validator.trainName(name);
		Validator.station(source);
		Validator.station(destination);
		if (source.trim().equalsIgnoreCase(destination.trim())) {
			throw new RailwayException("Source and destination must be different.");
		}
		if (seats < 1 || seats > MAX_SEATS) {
			throw new RailwayException("Seats must be between 1 and " + MAX_SEATS + ".");
		}
		if (Double.isNaN(fare) || fare <= 0 || fare > MAX_FARE) {
			throw new RailwayException("Fare must be greater than 0 and at most " + (int) MAX_FARE + ".");
		}
	}

	private void validateTimes(LocalTime departure, LocalTime arrival) throws RailwayException {
		if (departure.equals(arrival)) {
			throw new RailwayException("Departure and arrival times must be different.");
		}
	}

	public Train addTrain(String name, String source, String destination,
			LocalTime departure, LocalTime arrival, int seats, double fare)
			throws RailwayException {
		validateTrainFields(name, source, destination, seats, fare);
		validateTimes(departure, arrival);
		Train train = new Train(nextId("TR", trains.keySet(), 3), name.trim(), source.trim(),
				destination.trim(), departure, arrival, seats, fare);
		trains.put(train.getTrainID(), train);
		save();
		return train;
	}

	public Train updateTrainDetails(String trainId, String name, String source, String destination,
			int seats, double fare) throws RailwayException {
		Train train = requireTrain(trainId);
		validateTrainFields(name, source, destination, seats, fare);
		LocalDateTime now = now();
		boolean routeChanged = !train.getSourceStation().equalsIgnoreCase(source.trim())
				|| !train.getDestination().equalsIgnoreCase(destination.trim());
		if (routeChanged && train.hasActiveBookings(now)) {
			throw new RailwayException("The route cannot change while there are upcoming bookings.");
		}
		if (seats < train.highestActiveSeat(now)) {
			throw new RailwayException("Seats cannot be reduced below " + train.highestActiveSeat(now)
					+ ", which has an upcoming booking.");
		}
		train.setTrainName(name.trim());
		train.setSourceStation(source.trim());
		train.setDestination(destination.trim());
		train.setTotalSeats(seats);
		train.setFarePerSeat(fare);
		save();
		return train;
	}

	public Train updateSchedule(String trainId, LocalTime departure, LocalTime arrival)
			throws RailwayException {
		Train train = requireTrain(trainId);
		validateTimes(departure, arrival);
		train.setDepartureTime(departure);
		train.setArrivalTime(arrival);
		save();
		return train;
	}

	public void deleteTrain(String trainId) throws RailwayException {
		Train train = requireTrain(trainId);
		if (train.hasActiveBookings(now())) {
			throw new RailwayException("Train " + train.getTrainID()
					+ " has upcoming bookings and cannot be deleted.");
		}
		trains.remove(train.getTrainID());
		save();
	}

	public List<Train> listTrains() {
		return new ArrayList<Train>(trains.values());
	}

	public List<Ticket> bookingsFor(String trainId, LocalDate date) throws RailwayException {
		Train train = requireTrain(trainId);
		List<Ticket> result = new ArrayList<Ticket>();
		for (Ticket t : train.getTickets()) {
			if (t.getStatus() == BookingStatus.CONFIRMED && t.getJourneyDate().equals(date)) {
				result.add(t);
			}
		}
		Collections.sort(result, new Comparator<Ticket>() {
			@Override
			public int compare(Ticket a, Ticket b) {
				return Integer.compare(a.getSeatNumber(), b.getSeatNumber());
			}
		});
		return result;
	}

	public Train findTrain(String trainId) throws RailwayException {
		return requireTrain(trainId);
	}

}
