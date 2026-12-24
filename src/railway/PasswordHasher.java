package railway;

import java.nio.charset.StandardCharsets;
import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;

import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class PasswordHasher {

	private static final int ITERATIONS = 65536;
	private static final int KEY_BITS = 256;
	private static final SecureRandom RANDOM = new SecureRandom();

	private PasswordHasher() {
	}

	static String newSalt() {
		byte[] salt = new byte[16];
		RANDOM.nextBytes(salt);
		return toHex(salt);
	}

	static String hash(String salt, String password) {
		try {
			PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), fromHex(salt), ITERATIONS, KEY_BITS);
			SecretKeyFactory factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256");
			return toHex(factory.generateSecret(spec).getEncoded());
		} catch (GeneralSecurityException e) {
			throw new IllegalStateException("Password hashing is not available on this JVM", e);
		}
	}

	static boolean matches(String salt, String expectedHash, String password) {
		byte[] actual = hash(salt, password).getBytes(StandardCharsets.UTF_8);
		byte[] expected = expectedHash.getBytes(StandardCharsets.UTF_8);
		return MessageDigest.isEqual(actual, expected);
	}

	private static String toHex(byte[] bytes) {
		StringBuilder sb = new StringBuilder(bytes.length * 2);
		for (byte b : bytes) {
			sb.append(String.format("%02x", b));
		}
		return sb.toString();
	}

	private static byte[] fromHex(String hex) {
		byte[] out = new byte[hex.length() / 2];
		for (int i = 0; i < out.length; i++) {
			out[i] = (byte) Integer.parseInt(hex.substring(2 * i, 2 * i + 2), 16);
		}
		return out;
	}

}
