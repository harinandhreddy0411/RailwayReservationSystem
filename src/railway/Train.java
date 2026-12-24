package railway;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;

public class Train {

	private final String trainID;
	private String trainName;
	private String sourceStation;
	private String destination;
	private LocalTime departureTime;
	private LocalTime arrivalTime;
	private int totalSeats;
	private double farePerSeat;

	private final List<Ticket> tickets = new ArrayList<Ticket>();

	public Train(String trainID, String trainName, String sourceStation,
			String destination, LocalTime departureTime, LocalTime arrivalTime,
			int totalSeats, double farePerSeat) {
		this.trainID       = trainID;
		this.trainName     = trainName;
		this.sourceStation = sourceStation;
		this.destination   = destination;
		this.departureTime = departureTime;
		this.arrivalTime   = arrivalTime;
		this.totalSeats    = totalSeats;
		this.farePerSeat   = farePerSeat;
	}

	public boolean connects(String source, String dest) {
		return sourceStation.equalsIgnoreCase(source.trim())
				&& destination.equalsIgnoreCase(dest.trim());
	}

	public Set<Integer> bookedSeats(LocalDate date) {
		Set<Integer> seats = new TreeSet<Integer>();
		for (Ticket t : tickets) {
			if (t.getStatus() == BookingStatus.CONFIRMED && t.getJourneyDate().equals(date)) {
				seats.add(t.getSeatNumber());
			}
		}
		return seats;
	}

	public int availableSeats(LocalDate date) {
		return totalSeats - bookedSeats(date).size();
	}

	public boolean isSeatFree(LocalDate date, int seat) {
		return seat >= 1 && seat <= totalSeats && !bookedSeats(date).contains(seat);
	}

	public void addTicket(Ticket ticket) {
		tickets.add(ticket);
	}

	public List<Ticket> getTickets() {
		return Collections.unmodifiableList(tickets);
	}

	public boolean hasActiveBookings(LocalDateTime now) {
		for (Ticket t : tickets) {
			if (t.isActive(now)) {
				return true;
			}
		}
		return false;
	}

	public int highestActiveSeat(LocalDateTime now) {
		int highest = 0;
		for (Ticket t : tickets) {
			if (t.isActive(now) && t.getSeatNumber() > highest) {
				highest = t.getSeatNumber();
			}
		}
		return highest;
	}

	public String getSchedule() {
		return trainID + " | " + trainName
				+ " | " + sourceStation + " to " + destination
				+ " | Dep: " + departureTime
				+ " | Arr: " + arrivalTime
				+ " | Seats: " + totalSeats
				+ " | Fare: Rs." + String.format("%.2f", farePerSeat);
	}

	public String getTrainID()       { return trainID; }
	public String getTrainName()     { return trainName; }
	public String getSourceStation() { return sourceStation; }
	public String getDestination()   { return destination; }
	public LocalTime getDepartureTime() { return departureTime; }
	public LocalTime getArrivalTime()   { return arrivalTime; }
	public int getTotalSeats()       { return totalSeats; }
	public double getFarePerSeat()   { return farePerSeat; }

	public void setTrainName(String trainName)         { this.trainName = trainName; }
	public void setSourceStation(String sourceStation) { this.sourceStation = sourceStation; }
	public void setDestination(String destination)     { this.destination = destination; }
	public void setDepartureTime(LocalTime departureTime) { this.departureTime = departureTime; }
	public void setArrivalTime(LocalTime arrivalTime)     { this.arrivalTime = arrivalTime; }
	public void setTotalSeats(int totalSeats)          { this.totalSeats = totalSeats; }
	public void setFarePerSeat(double farePerSeat)     { this.farePerSeat = farePerSeat; }

	String[] toRecord() {
		return new String[] { trainID, trainName, sourceStation, destination,
				departureTime.toString(), arrivalTime.toString(),
				String.valueOf(totalSeats), String.valueOf(farePerSeat) };
	}

	static Train fromRecord(String[] r) throws RailwayException {
		if (r.length != 8) {
			throw new RailwayException("Corrupt train record: expected 8 fields but found " + r.length + ".");
		}
		try {
			return new Train(r[0], r[1], r[2], r[3],
					LocalTime.parse(r[4]), LocalTime.parse(r[5]),
					Integer.parseInt(r[6]), Double.parseDouble(r[7]));
		} catch (NumberFormatException | DateTimeParseException e) {
			throw new RailwayException("Corrupt train record for " + r[0] + ".", e);
		}
	}

}
