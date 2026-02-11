package com.urlshortener.security.useragent;

import ua_parser.Client;
import ua_parser.Parser;

/**
 * User agent parser for extracting device, OS, and browser information.
 */
public class UserAgentParser {
    
    private final Parser uaParser;
    
    public UserAgentParser() {
        this.uaParser = new Parser();
    }
    
    /**
     * Parse user agent string into structured data.
     */
    public UserAgentInfo parse(String userAgentString) {
        if (userAgentString == null || userAgentString.isBlank()) {
            return UserAgentInfo.unknown();
        }
        
        Client client = uaParser.parse(userAgentString);
        
        String browser = buildBrowserString(client);
        String os = buildOsString(client);
        String device = client.device != null ? client.device.family : "Unknown";
        DeviceType deviceType = determineDeviceType(client, userAgentString);
        boolean isBot = detectBot(client, userAgentString);
        
        return new UserAgentInfo(browser, os, device, deviceType, isBot);
    }
    
    private String buildBrowserString(Client client) {
        if (client.userAgent == null) return "Unknown";
        String family = client.userAgent.family;
        String major = client.userAgent.major;
        if (major != null && !major.isBlank()) {
            return family + " " + major;
        }
        return family;
    }
    
    private String buildOsString(Client client) {
        if (client.os == null) return "Unknown";
        String family = client.os.family;
        String major = client.os.major;
        if (major != null && !major.isBlank()) {
            return family + " " + major;
        }
        return family;
    }
    
    private DeviceType determineDeviceType(Client client, String ua) {
        String uaLower = ua.toLowerCase();
        
        if (client.device != null) {
            String device = client.device.family.toLowerCase();
            if (device.contains("spider") || device.contains("bot") || device.contains("crawler")) {
                return DeviceType.BOT;
            }
        }
        
        if (uaLower.contains("mobile") || uaLower.contains("android") || 
            uaLower.contains("iphone") || uaLower.contains("ipod")) {
            return DeviceType.MOBILE;
        }
        
        if (uaLower.contains("ipad") || uaLower.contains("tablet")) {
            return DeviceType.TABLET;
        }
        
        if (uaLower.contains("smart-tv") || uaLower.contains("smarttv") || 
            uaLower.contains("googletv") || uaLower.contains("appletv")) {
            return DeviceType.SMART_TV;
        }
        
        return DeviceType.DESKTOP;
    }
    
    private boolean detectBot(Client client, String ua) {
        String uaLower = ua.toLowerCase();
        
        // Check device family
        if (client.device != null) {
            String device = client.device.family.toLowerCase();
            if (device.contains("spider") || device.contains("bot") || device.contains("crawler")) {
                return true;
            }
        }
        
        // Check common bot patterns
        String[] botPatterns = {
            "googlebot", "bingbot", "slurp", "duckduckbot", "baiduspider",
            "yandexbot", "facebookexternalhit", "twitterbot", "linkedinbot",
            "crawler", "spider", "scraper", "headless", "phantomjs", "selenium"
        };
        
        for (String pattern : botPatterns) {
            if (uaLower.contains(pattern)) {
                return true;
            }
        }
        
        return false;
    }
    
    public record UserAgentInfo(
        String browser,
        String os,
        String device,
        DeviceType deviceType,
        boolean isBot
    ) {
        public static UserAgentInfo unknown() {
            return new UserAgentInfo("Unknown", "Unknown", "Unknown", DeviceType.UNKNOWN, false);
        }
    }
    
    public enum DeviceType {
        DESKTOP("desktop"),
        MOBILE("mobile"),
        TABLET("tablet"),
        SMART_TV("smart_tv"),
        BOT("bot"),
        UNKNOWN("unknown");
        
        private final String value;
        
        DeviceType(String value) {
            this.value = value;
        }
        
        public String getValue() {
            return value;
        }
    }
}
