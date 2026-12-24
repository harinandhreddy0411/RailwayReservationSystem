package railway;

import java.util.regex.Pattern;

final class Validator {

	private static final Pattern EMAIL = Pattern.compile("^[^@\\s|]+@[^@\\s|]+\\.[^@\\s|]+$");

	private Validator() {
	}

	static String text(String value, String field, int maxLength) throws RailwayException {
		String v = value == null ? "" : value.trim();
		if (v.isEmpty()) {
			throw new RailwayException(field + " cannot be empty.");
		}
		if (v.length() > maxLength) {
			throw new RailwayException(field + " must be at most " + maxLength + " characters.");
		}
		if (v.indexOf('|') >= 0 || v.indexOf('\n') >= 0 || v.indexOf('\r') >= 0) {
			throw new RailwayException(field + " contains a character that is not allowed.");
		}
		return v;
	}

	static String name(String value) throws RailwayException {
		String v = text(value, "Name", 50);
		if (v.length() < 2) {
			throw new RailwayException("Name must have at least 2 characters.");
		}
		for (char c : v.toCharArray()) {
			if (!Character.isLetter(c) && c != ' ' && c != '.' && c != '\'' && c != '-') {
				throw new RailwayException("Name can contain only letters, spaces, dots, hyphens and apostrophes.");
			}
		}
		return v;
	}

	static String phone(String value) throws RailwayException {
		String v = text(value, "Phone number", 15);
		if (!v.matches("\\d{10}")) {
			throw new RailwayException("Phone number must be exactly 10 digits.");
		}
		return v;
	}

	static String email(String value) throws RailwayException {
		String v = text(value, "Email", 80);
		if (!EMAIL.matcher(v).matches()) {
			throw new RailwayException("Enter a valid email address.");
		}
		return v;
	}

	static String password(String value) throws RailwayException {
		if (value == null || value.length() < 6) {
			throw new RailwayException("Password must be at least 6 characters.");
		}
		return value;
	}

	static String station(String value) throws RailwayException {
		return text(value, "Station name", 40);
	}

	static String trainName(String value) throws RailwayException {
		return text(value, "Train name", 50);
	}

}
