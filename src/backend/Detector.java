package backend;

import java.net.URI;

// Backend class that checks URLs and Messages using Option A rules
public class Detector {

    public Result check(Item item) {
        if (item == null) {
            return new Result("N/A", "UNKNOWN", "", "Not Verified",
                    "Null Input", "Item is null; evaluation aborted.");
        }

        String id = (item.id != null) ? item.id : "N/A";
        String type = (item.type != null) ? item.type.trim() : "";
        String text = item.text;

        

        // Rule 1: If input is empty, NEVER return Safe/Low -> return "Not Verified"
        if (text == null || text.trim().isEmpty()) {
            return new Result(id, type.isEmpty() ? "UNKNOWN" : type, "",
                    "Not Verified", "Empty Input Error", "Empty input string; risk evaluation aborted.");
        }

        String cleanText = text.trim();

        if (type.equalsIgnoreCase("URL")) {
            return checkUrl(id, "URL", cleanText);
        } else if (type.equalsIgnoreCase("MESSAGE")) {
            return checkMessage(id, "MESSAGE", cleanText);
        } else {
            return new Result(id, type, cleanText, "Not Verified",
                    "Invalid Type", "Type must be URL or MESSAGE.");
        }
    }

    private Result checkUrl(String id, String type, String url) {
        // Must start with http:// or https://
        if (!url.startsWith("http://") && !url.startsWith("https://")) {
            return new Result(id, type, url, "Not Verified",
                    "Malformed URL Input", "Invalid URL scheme syntax; triggers input validation error.");
        }

        // Try to extract the domain name (host) using URI
        String host = "";
        try {
            URI uri = new URI(url); // Parses the URL structure
            host = uri.getHost();
            if (host == null || host.isEmpty()) {
                return new Result(id, type, url, "Not Verified",
                        "Malformed URL Input", "Missing hostname in URL.");
            }
        } catch (Exception e) {
            // If URL is broken, return "Not Verified" without crashing
            return new Result(id, type, url, "Not Verified",
                    "Malformed URL Input", "Invalid URL syntax; triggers input validation error.");
        }
        host = host.toLowerCase();   // "PAYPAL-login.xyz" is checked like "paypal-login.xyz"
        int score = 0;
        String why = "";

        // Rule: contains '@' symbol in URL
        if (url.contains("@")) {
            score += 6; why += "Contains @ symbol (+6); ";
        }

        // Rule: hostname is an IP address (like 192.168.1.50)
        boolean isIp = host.matches("^\\d+\\.\\d+\\.\\d+\\.\\d+$");
        if (isIp) {
            score += 6; why += "Hostname is an IP address (+6); ";
        }

        // Rule: no real domain (no ".com", ".org"...), e.g. https://qwqrewrewe
        if (!isIp && !host.contains(".") && !host.equals("localhost")) {
            score += 6; why += "No real domain name (+6); ";
        }


        // Rule: too many subdomains (3 or more dots) - an IP is not counted here
        int dots = host.length() - host.replace(".", "").length();
        if (!isIp && (dots >= 3 || (host.contains("-") && dots >= 2 && !host.startsWith("www.")))) {
            score += 6; why += "Misleading subdomains (+6); ";
        }

        // Rule: brand name used in a domain that is not the brand's real site
        if (host.matches(".*\\b(amazon|paypal|google|apple|microsoft|facebook|netflix)\\b.*")
                && !host.matches("(.*\\.)?(amazon|paypal|google|apple|microsoft|facebook|netflix)\\.(com|net|org|[a-z]{2}|co\\.[a-z]{2}|com\\.[a-z]{2})")) {
            score += 6; why += "Brand name in a fake domain (+6); ";
        }

        // Rule: uses http:// instead of https://
        if (url.startsWith("http://")) {
            score += 3; why += "Uses unencrypted HTTP (+3); ";
        }

        // Rule: link shortener hides the real destination
        if (host.matches("bit\\.ly|tinyurl\\.com|t\\.co|goo\\.gl|is\\.gd|cutt\\.ly|ow\\.ly")) {
            score += 3; why += "Link shortener (+3); ";
        }

        return result(id, type, url, score, why);
    }

    private Result checkMessage(String id, String type, String msg) {
        String m = msg.toLowerCase();
        int score = 0;
        String why = "";

        if (has(m, "24 hours", "urgent", "immediately", "act now", "final notice")) {
            score += 3; why += "Urgency words (+3); ";
        }
        if (has(m, "suspension", "suspended", "locked", "verify", "verification required")) {
            score += 3; why += "Account threat (+3); ";
        }
        if (has(m, "password", "pin", "cvv", "card number", "otp", "verification code")) {
            score += 6; why += "Asks for password / code / card (+6); ";
        }
        if (has(m, "you won", "winner", "prize", "lottery", "gift card", "claim")) {
            score += 4; why += "Prize or money lure (+4); ";
        }
        if (m.matches("(?s).*https?://\\d+\\.\\d+\\.\\d+\\.\\d+.*")) {
            score += 6; why += "Link to an IP address (+6); ";
        }
        if (has(m, "account", "review", "notification settings")) {
            score += 3; why += "Account / review notification (+3); ";
        } else if (m.contains("http") || m.contains("www.")) {
            score += 2; why += "Contains a link (+2); ";
        }

        return result(id, type, msg, score, why);
    }

    // Cumulative score -> risk level: 0-2 Low, 3-5 Medium, 6 or more High
    private Result result(String id, String type, String text, int score, String why) {
        String risk = score >= 6 ? "High" : score >= 3 ? "Medium" : "Low";
        if (why.isEmpty()) why = "No suspicious signs found";
        return new Result(id, type, text, risk, risk + " risk (score " + score + ")", why.replaceAll("; $", ""));
    }

    // true if the text contains one of the words as a whole word ("pin" but not "opinion")
    private static boolean has(String text, String... words) {
        for (String w : words) {
            if (text.matches("(?s).*\\b" + w + "\\b.*")) return true;
        }
        return false;
    }
}
