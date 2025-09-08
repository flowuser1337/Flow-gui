package dev.lvstrng.argon.utils;

import java.net.NetworkInterface;
import java.security.MessageDigest;
import java.util.Formatter;
import java.util.Locale;

public class HWID {

    private static String hwid = null;

    public static String getHWID() {
        if (hwid == null) {
            try {
                // Concatenar varios identificadores del sistema
                String toEncrypt = System.getProperty("os.name") +
                                   System.getProperty("os.arch") +
                                   System.getProperty("os.version") +
                                   System.getenv("PROCESSOR_IDENTIFIER") +
                                   System.getenv("COMPUTERNAME");

                // Obtener la dirección MAC de la primera interfaz de red disponible
                NetworkInterface network = NetworkInterface.getNetworkInterfaces().nextElement();
                byte[] mac = network.getHardwareAddress();
                if (mac != null) {
                    StringBuilder sb = new StringBuilder();
                    for (int i = 0; i < mac.length; i++) {
                        sb.append(String.format("%02X%s", mac[i], (i < mac.length - 1) ? "-" : ""));
                    }
                    toEncrypt += sb.toString();
                }

                // Generar un hash SHA-256 de la cadena resultante
                MessageDigest sha256 = MessageDigest.getInstance("SHA-256");
                byte[] hash = sha256.digest(toEncrypt.getBytes());
                
                // Formatear el hash como una cadena hexadecimal
                Formatter formatter = new Formatter();
                for (byte b : hash) {
                    formatter.format("%02x", b);
                }
                hwid = formatter.toString();
                formatter.close();

            } catch (Exception e) {
                // En caso de error, generar un HWID basado en algo simple
                hwid = "fallback-" + "generic-hwid".hashCode();
                e.printStackTrace();
            }
        }
        return hwid;
    }
}