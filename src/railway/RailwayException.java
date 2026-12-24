package railway;

public class RailwayException extends Exception {

	private static final long serialVersionUID = 1L;

	public RailwayException(String message) {
		super(message);
	}

	public RailwayException(String message, Throwable cause) {
		super(message, cause);
	}

}
