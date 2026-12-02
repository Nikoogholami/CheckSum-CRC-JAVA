import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Scanner;

/**
 * Checksum + CRC in one program, implemented by hand (no ready-made classes
 * like CRC32 or MessageDigest).
 *
 * Algorithms:
 *   1) Simple checksum    : sum of all bytes mod 256
 *   2) Internet checksum  : 16-bit one's complement sum (RFC 1071 style)
 *   3) CRC-32 (bitwise)   : polynomial division with XOR, bit by bit
 *   4) CRC-32 (table)     : same result, faster, uses a precomputed table
 */
public class CheckSumCRC {


    static int simpleChecksum(byte[] data) {
        int sum = 0;
        for (byte b : data) {
            sum += (b & 0xFF);
        }
        return sum % 256;
    }


    static int internetChecksum(byte[] data) {
        long sum = 0;
        int i = 0;
        while (i + 1 < data.length) {
            int word = ((data[i] & 0xFF) << 8) | (data[i + 1] & 0xFF);
            sum += word;
            i += 2;
        }
        if (i < data.length) {
            sum += (data[i] & 0xFF) << 8;
        }
        while ((sum >> 16) != 0) {                // fold carry bits
            sum = (sum & 0xFFFF) + (sum >> 16);
        }
        return (int) (~sum & 0xFFFF);             // one's complement
    }


    static final int POLY = 0xEDB88320;

    static int crc32Bitwise(byte[] data) {
        int crc = 0xFFFFFFFF;
        for (byte b : data) {
            crc ^= (b & 0xFF);
            for (int bit = 0; bit < 8; bit++) {
                if ((crc & 1) != 0) {
                    crc = (crc >>> 1) ^ POLY;
                } else {
                    crc = crc >>> 1;
                }
            }
        }
        return ~crc;
    }


    static final int[] TABLE = new int[256];

    static {
        for (int n = 0; n < 256; n++) {
            int c = n;
            for (int bit = 0; bit < 8; bit++) {
                c = ((c & 1) != 0) ? (c >>> 1) ^ POLY : (c >>> 1);
            }
            TABLE[n] = c;
        }
    }

    static int crc32Table(byte[] data) {
        int crc = 0xFFFFFFFF;
        for (byte b : data) {
            crc = TABLE[(crc ^ b) & 0xFF] ^ (crc >>> 8);
        }
        return ~crc;
    }



    static void printAll(byte[] data) {
        System.out.println("Length            : " + data.length + " bytes");
        System.out.printf("Simple checksum   : %d (0x%02x)%n", simpleChecksum(data), simpleChecksum(data));
        System.out.printf("Internet checksum : 0x%04x%n", internetChecksum(data));
        System.out.printf("CRC-32 (bitwise)  : %08x%n", crc32Bitwise(data));
        System.out.printf("CRC-32 (table)    : %08x%n", crc32Table(data));
    }

    // Demo: send data with its CRC, flip one bit "in transit", receiver checks
    static void simulateTransmission(byte[] data) {
        if (data.length == 0) {
            System.out.println("Empty input, nothing to simulate.");
            return;
        }
        int sentCrc = crc32Table(data);
        System.out.printf("Sender computes CRC-32 : %08x%n", sentCrc);

        byte[] received = data.clone();
        received[0] ^= 0x01;                       // flip the lowest bit of the first byte
        System.out.println("One bit flipped in transit (first byte).");

        int recvCrc = crc32Table(received);
        System.out.printf("Receiver computes CRC-32: %08x%n", recvCrc);
        System.out.println(recvCrc == sentCrc
                ? "Result: data looks OK."
                : "Result: ERROR DETECTED, data was corrupted!");

        System.out.println();
        System.out.printf("Simple checksum before/after: %d / %d%n",
                simpleChecksum(data), simpleChecksum(received));
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in, StandardCharsets.UTF_8);

        while (true) {
            System.out.println();
            System.out.println("=== Checksum & CRC Tool ===");
            System.out.println("1) Calculate for a text");
            System.out.println("2) Calculate for a file");
            System.out.println("3) Error detection demo (flip one bit)");
            System.out.println("0) Exit");
            System.out.print("Choose: ");

            String choice = sc.nextLine().trim();
            try {
                switch (choice) {
                    case "1":
                        System.out.print("Enter text: ");
                        printAll(sc.nextLine().getBytes(StandardCharsets.UTF_8));
                        break;
                    case "2":
                        System.out.print("Enter file path: ");
                        printAll(Files.readAllBytes(Paths.get(stripQuotes(sc.nextLine()))));
                        break;
                    case "3":
                        System.out.print("Enter text: ");
                        simulateTransmission(sc.nextLine().getBytes(StandardCharsets.UTF_8));
                        break;
                    case "0":
                        System.out.println("Bye!");
                        return;
                    default:
                        System.out.println("Invalid choice.");
                }
            } catch (IOException e) {
                System.out.println("File error: " + e.getMessage());
            } catch (RuntimeException e) {
                System.out.println("Invalid input: " + e.getMessage());
            }
        }
    }


    static String stripQuotes(String s) {
        s = s.trim();
        if (s.length() >= 2 && s.startsWith("\"") && s.endsWith("\"")) {
            s = s.substring(1, s.length() - 1);
        }
        return s;
    }
}