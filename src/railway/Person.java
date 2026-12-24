package railway;

public abstract class Person {

	private final String id;
	private String name;
	private String phoneNumber;
	private String email;
	private final String salt;
	private final String passwordHash;

	protected Person(String id, String name, String phoneNumber, String email,
			String salt, String passwordHash) {
		this.id           = id;
		this.name         = name;
		this.phoneNumber  = phoneNumber;
		this.email        = email;
		this.salt         = salt;
		this.passwordHash = passwordHash;
	}

	public String getId()          { return id; }
	public String getName()        { return name; }
	public String getPhoneNumber() { return phoneNumber; }
	public String getEmail()       { return email; }

	public void setName(String name)               { this.name = name; }
	public void setPhoneNumber(String phoneNumber) { this.phoneNumber = phoneNumber; }
	public void setEmail(String email)             { this.email = email; }

	public boolean checkPassword(String password) {
		return password != null && PasswordHasher.matches(salt, passwordHash, password);
	}

	protected String[] baseRecord() {
		return new String[] { id, name, phoneNumber, email, salt, passwordHash };
	}

	public abstract String getRole();

	public abstract void display();

}
