import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyFactory;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.PrivateKey;
import java.security.Signature;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.X509EncodedKeySpec;
import java.util.Base64;

/**
 * Signs the list of official badges. Only KINGPIGGY17 needs this.
 *
 *   java tools/badges/BadgeTool.java keygen badge-key.txt                      makes a new key, prints the public half for OfficialList.java
 *   java tools/badges/BadgeTool.java sign   badge-key.txt badges.json          writes badges.sig next to it
 *   java tools/badges/BadgeTool.java check  PUBLIC_KEY    badges.json          checks badges.sig
 *
 * Raise "serial" in badges.json by one every time, older lists are ignored. The key file must never be uploaded.
 */
public final class BadgeTool {
	public static void main(String[] a) throws Exception {
		switch (a.length == 0 ? "" : a[0]) {
			case "keygen" -> {
				Path out = Path.of(a[1]);
				if (Files.exists(out)) {
					throw new IllegalStateException(out + " exists already, nothing was changed");
				}
				KeyPair k = KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
				Files.writeString(out, Base64.getEncoder().encodeToString(k.getPrivate().getEncoded()));
				System.out.println(Base64.getEncoder().encodeToString(k.getPublic().getEncoded()));
			}
			case "sign" -> {
				PrivateKey k = KeyFactory.getInstance("Ed25519").generatePrivate(new PKCS8EncodedKeySpec(Base64.getDecoder().decode(Files.readString(Path.of(a[1])).strip())));
				Path list = Path.of(a[2]);
				Signature s = Signature.getInstance("Ed25519");
				s.initSign(k);
				s.update(Files.readAllBytes(list));
				Path sig = list.resolveSibling("badges.sig");
				Files.writeString(sig, Base64.getEncoder().encodeToString(s.sign()), StandardCharsets.US_ASCII);
				System.out.println("signed: " + sig);
			}
			case "check" -> {
				Signature s = Signature.getInstance("Ed25519");
				s.initVerify(KeyFactory.getInstance("Ed25519").generatePublic(new X509EncodedKeySpec(Base64.getDecoder().decode(a[1]))));
				Path list = Path.of(a[2]);
				s.update(Files.readAllBytes(list));
				System.out.println(s.verify(Base64.getDecoder().decode(Files.readString(list.resolveSibling("badges.sig")).strip())) ? "genuine" : "NOT genuine");
			}
			default -> System.out.println("keygen | sign | check, see the comment in this file");
		}
	}
}
