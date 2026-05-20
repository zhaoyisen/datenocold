package com.datenocold.server.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "datenocold")
public class ServerProperties {
    private final Ai ai = new Ai();
    private final Quota quota = new Quota();
    private final Credit credit = new Credit();
    private final Admin admin = new Admin();

    public Ai getAi() {
        return ai;
    }

    public Quota getQuota() {
        return quota;
    }

    public Credit getCredit() {
        return credit;
    }

    public Admin getAdmin() {
        return admin;
    }

    public static class Ai {
        private String baseUrl = "https://api.openai.com/v1";
        private String apiKey = "";
        private String model = "gpt-4o-mini";
        private int connectTimeoutMs = 15000;
        private int readTimeoutMs = 45000;

        public String getBaseUrl() {
            return baseUrl;
        }

        public void setBaseUrl(String baseUrl) {
            this.baseUrl = baseUrl;
        }

        public String getApiKey() {
            return apiKey;
        }

        public void setApiKey(String apiKey) {
            this.apiKey = apiKey;
        }

        public String getModel() {
            return model;
        }

        public void setModel(String model) {
            this.model = model;
        }

        public int getConnectTimeoutMs() {
            return connectTimeoutMs;
        }

        public void setConnectTimeoutMs(int connectTimeoutMs) {
            this.connectTimeoutMs = connectTimeoutMs;
        }

        public int getReadTimeoutMs() {
            return readTimeoutMs;
        }

        public void setReadTimeoutMs(int readTimeoutMs) {
            this.readTimeoutMs = readTimeoutMs;
        }
    }

    public static class Quota {
        private int freeDailyLimit = 20;

        public int getFreeDailyLimit() {
            return freeDailyLimit;
        }

        public void setFreeDailyLimit(int freeDailyLimit) {
            this.freeDailyLimit = freeDailyLimit;
        }
    }

    public static class Credit {
        private int initialBalance = 20;

        public int getInitialBalance() {
            return initialBalance;
        }

        public void setInitialBalance(int initialBalance) {
            this.initialBalance = initialBalance;
        }
    }

    public static class Admin {
        private String token = "";

        public String getToken() {
            return token;
        }

        public void setToken(String token) {
            this.token = token;
        }
    }
}
