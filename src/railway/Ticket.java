package railway;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;

public class Ticket {

	private final String ticketID;
	private final String passengerID;
	private final String trainID;
	private final String trainName;
	private final String sourceStation;
	private final String destination;
	private final LocalDate journeyDate;
	private final LocalTime departureTime;
	private final LocalTime arrivalTime;
	private final int seatNumber;
	private final double fare;
	private BookingStatus status;
	private final LocalDateTime bookedAt;

	private Ticket(String ticketID, String passengerID, String trainID,
			String trainName, String sourceStation, String destination,
			LocalDate journeyDate, LocalTime departureTime, LocalTime arrivalTime,
			int seatNumber, double fare, BookingStatus status, LocalDateTime bookedAt) {
		this.ticketID      = ticketID;
		this.passengerID   = passengerID;
		this.trainID       = trainID;
		this.trainName     = trainName;
		this.sourceStation = sourceStation;
		this.destination   = destination;
		this.journeyDate   = journeyDate;
		this.departureTime = departureTime;
		this.arrivalTime   = arrivalTime;
		this.seatNumber    = seatNumber;
		this.fare          = fare;
		this.status        = status;
		this.bookedAt      = bookedAt;
	}

	static Ticket issue(String ticketID, String passengerID, Train train,
			LocalDate journeyDate, int seatNumber, LocalDateTime bookedAt) {
		return new Ticket(ticketID, passengerID, train.getTrainID(),
				train.getTrainName(), train.getSourceStation(), train.getDestination(),
				journeyDate, train.getDepartureTime(), train.getArrivalTime(),
				seatNumber, train.getFarePerSeat(), BookingStatus.CONFIRMED, bookedAt);
	}

	public void cancel() throws RailwayException {
		if (status == BookingStatus.CANCELLED) {
			throw new RailwayException("Ticket " + ticketID + " is already cancelled.");
		}
		status = BookingStatus.CANCELLED;
	}

	public LocalDateTime getDepartureDateTime() {
		return LocalDateTime.of(journeyDate, departureTime);
	}

	public boolean isActive(LocalDateTime now) {
		return status == BookingStatus.CONFIRMED && getDepartureDateTime().isAfter(now);
	}

	public String getStatusLabel(LocalDateTime now) {
		if (status == BookingStatus.CANCELLED) {
			return "CANCELLED";
		}
		return getDepartureDateTime().isAfter(now) ? "CONFIRMED" : "COMPLETED";
	}

	public void display(LocalDateTime now) {
		System.out.println("----------------- TICKET -----------------");
		System.out.println("Ticket ID    : " + ticketID);
		System.out.println("Passenger ID : " + passengerID);
		System.out.println("Train        : " + trainID + " " + trainName);
		System.out.println("Route        : " + sourceStation + " to " + destination);
		System.out.println("Journey date : " + journeyDate);
		System.out.println("Departure    : " + departureTime);
		System.out.println("Arrival      : " + arrivalTime);
		System.out.println("Seat         : " + seatNumber);
		System.out.println("Fare         : Rs." + String.format("%.2f", fare));
		System.out.println("Status       : " + getStatusLabel(now));
		System.out.println("------------------------------------------");
	}

	public String getTicketID()           { return ticketID; }
	public String getPassengerID()        { return passengerID; }
	public String getTrainID()            { return trainID; }
	public String getTrainName()          { return trainName; }
	public String getSourceStation()      { return sourceStation; }
	public String getDestination()        { return destination; }
	public LocalDate getJourneyDate()     { return journeyDate; }
	public LocalTime getDepartureTime()   { return departureTime; }
	public LocalTime getArrivalTime()     { return arrivalTime; }
	public int getSeatNumber()            { return seatNumber; }
	public double getFare()               { return fare; }
	public BookingStatus getStatus()      { return status; }
	public LocalDateTime getBookedAt()    { return bookedAt; }

	String[] toRecord() {
		return new String[] { ticketID, passengerID, trainID, trainName,
				sourceStation, destination, journeyDate.toString(),
				departureTime.toString(), arrivalTime.toString(),
				String.valueOf(seatNumber), String.valueOf(fare),
				status.name(), bookedAt.toString() };
	}

	static Ticket fromRecord(String[] r) throws RailwayException {
		if (r.length != 13) {
			throw new RailwayException("Corrupt ticket record: expected 13 fields but found " + r.length + ".");
		}
		try {
			return new Ticket(r[0], r[1], r[2], r[3], r[4], r[5],
					LocalDate.parse(r[6]), LocalTime.parse(r[7]), LocalTime.parse(r[8]),
					Integer.parseInt(r[9]), Double.parseDouble(r[10]),
					BookingStatus.valueOf(r[11]), LocalDateTime.parse(r[12]));
		} catch (IllegalArgumentException | DateTimeParseException e) {
			throw new RailwayException("Corrupt ticket record for " + r[0] + ".", e);
		}
	}

}
