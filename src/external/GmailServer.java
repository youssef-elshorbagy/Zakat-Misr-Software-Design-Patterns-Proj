package external;

import javax.net.ssl.SSLParameters;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Locale;

/** «external» Sends a real email through Gmail (SMTP over SSL). Used by communication.EmailStrategy. */
public class GmailServer {

    private static final int TIMEOUT_MS = 10_000;

    /** @return true when Gmail accepted the message */
    public boolean send(String to, String subject, String text) {
        String host = LiveConfig.get("email.host", "smtp.gmail.com");
        int port = Integer.parseInt(LiveConfig.get("email.port", "465"));
        String user = LiveConfig.get("email.user", "");
        String password = LiveConfig.get("email.appPassword", "").replace(" ", "");
        if (to == null || !to.matches("[^@\\s<>]+@[^@\\s<>]+")) return false;       // never put a broken address in the message

        try (SSLSocket socket = (SSLSocket) SSLSocketFactory.getDefault().createSocket()) {
            socket.connect(new InetSocketAddress(host, port), TIMEOUT_MS);
            socket.setSoTimeout(TIMEOUT_MS);
            SSLParameters ssl = socket.getSSLParameters();
            ssl.setEndpointIdentificationAlgorithm("HTTPS");       // check that this really is the mail server
            socket.setSSLParameters(ssl);

            BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            OutputStream out = socket.getOutputStream();
            expect(in, "220");
            command(in, out, "EHLO localhost", "250");
            command(in, out, "AUTH LOGIN", "334");
            command(in, out, base64(user), "334");
            command(in, out, base64(password), "235");
            command(in, out, "MAIL FROM:<" + user + ">", "250");
            command(in, out, "RCPT TO:<" + to + ">", "250");
            command(in, out, "DATA", "354");
            command(in, out, "From: Zakat Misr <" + user + ">\r\n"
                    + "To: <" + to + ">\r\n"
                    + "Subject: =?UTF-8?B?" + base64(subject) + "?=\r\n"
                    + "Date: " + DateTimeFormatter.RFC_1123_DATE_TIME.withLocale(Locale.ENGLISH).format(ZonedDateTime.now()) + "\r\n"
                    + "MIME-Version: 1.0\r\n"
                    + "Content-Type: text/plain; charset=UTF-8\r\n"
                    + "Content-Transfer-Encoding: base64\r\n\r\n"
                    + Base64.getMimeEncoder().encodeToString(text.getBytes(StandardCharsets.UTF_8))
                    + "\r\n.", "250");
            System.out.println("[GMAIL] sent to " + to);
            return true;
        } catch (IOException e) {
            System.out.println("[GMAIL] not sent: " + e.getMessage());
            return false;
        }
    }

    private static void command(BufferedReader in, OutputStream out, String line, String code) throws IOException {
        out.write((line + "\r\n").getBytes(StandardCharsets.UTF_8));
        out.flush();
        expect(in, code);
    }

    /** Reads one reply (it can have several lines) and checks its code. */
    private static void expect(BufferedReader in, String code) throws IOException {
        String line;
        do {
            line = in.readLine();
            if (line == null) throw new IOException("connection closed by the mail server");
        } while (line.length() > 3 && line.charAt(3) == '-');
        if (!line.startsWith(code)) throw new IOException(line);
    }

    private static String base64(String s) {
        return Base64.getEncoder().encodeToString(s.getBytes(StandardCharsets.UTF_8));
    }
}
