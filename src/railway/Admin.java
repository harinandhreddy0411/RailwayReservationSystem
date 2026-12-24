package railway;

public class Admin extends Person {

	public Admin(String id, String name, String phoneNumber, String email,
			String salt, String passwordHash) {
		super(id, name, phoneNumber, email, salt, passwordHash);
	}

	@Override
	public String getRole() {
		return "Admin";
	}

	@Override
	public void display() {
		System.out.println("Admin : " + getName()
				+ " | ID: " + getId()
				+ " | Email: " + getEmail());
	}

	String[] toRecord() {
		return baseRecord();
	}

	static Admin fromRecord(String[] r) throws RailwayException {
		if (r.length != 6) {
			throw new RailwayException("Corrupt admin record: expected 6 fields but found " + r.length + ".");
		}
		return new Admin(r[0], r[1], r[2], r[3], r[4], r[5]);
	}

}
