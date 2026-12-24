package railway;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Passenger extends Person {

	private final List<Ticket> tickets = new ArrayList<Ticket>();

	public Passenger(String id, String name, String phoneNumber, String email,
			String salt, String passwordHash) {
		super(id, name, phoneNumber, email, salt, passwordHash);
	}

	public void addTicket(Ticket ticket) {
		tickets.add(ticket);
	}

	public List<Ticket> getTickets() {
		return Collections.unmodifiableList(tickets);
	}

	public Ticket findTicket(String ticketID) {
		for (Ticket t : tickets) {
			if (t.getTicketID().equalsIgnoreCase(ticketID.trim())) {
				return t;
			}
		}
		return null;
	}

	@Override
	public String getRole() {
		return "Passenger";
	}

	@Override
	public void display() {
		System.out.println("Passenger : " + getName()
				+ " | ID: " + getId()
				+ " | Phone: " + getPhoneNumber()
				+ " | Bookings: " + tickets.size());
	}

	String[] toRecord() {
		return baseRecord();
	}

	static Passenger fromRecord(String[] r) throws RailwayException {
		if (r.length != 6) {
			throw new RailwayException("Corrupt passenger record: expected 6 fields but found " + r.length + ".");
		}
		return new Passenger(r[0], r[1], r[2], r[3], r[4], r[5]);
	}

}
