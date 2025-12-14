package com.example.airdata;

import org.springframework.boot.json.JacksonJsonParser;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

@RestController
public final class OpenSkyController {

    private static OpenSkyController INSTANCE;

    private final RestClient restClient = RestClient.builder().build();

    private String accessToken;

    private LocalDateTime expiryTime;

    public static OpenSkyController getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new OpenSkyController();
        }
        return INSTANCE;
    }

    private void getAuthorisation() {
        MultiValueMap<String, String> map = new LinkedMultiValueMap<>();
        map.add("grant_type", "client_credentials");
        try {
            readCredentials(map);
        } catch (IOException e) {
            throw new RuntimeException("Credentials couldn't be read : " + e.getMessage());
        }
        setAccessToken(restClient.post().uri("https://auth.opensky-network.org/auth/realms/opensky-network/protocol/openid-connect/token")
                .header("Content-Type", String.valueOf(MediaType.APPLICATION_FORM_URLENCODED))
                .body(map).retrieve().onStatus(HttpStatusCode::isError, (request, response) -> {
                    throw new RuntimeException("Authorization failed : " + response.getStatusCode().value() + " " + response.getStatusText());
                })
                .body(AuthorisationResponse.class));
    }

    private void readCredentials(MultiValueMap<String, String> map) throws IOException {
        File file = new File(Objects.requireNonNull(this.getClass().getClassLoader().getResource("credentials.json")).getFile());
        Map<String, Object> jsonValues = new JacksonJsonParser().parseMap(Files.readString(file.toPath()));
        map.add("client_id", (String) jsonValues.get("clientId"));
        map.add("client_secret", (String) jsonValues.get("clientSecret"));
    }

    public Set<String> getCountries(boolean arrival, LocalDate date) throws IOException {
        return getCountries(arrival, date, true);
    }

    public Set<String> getCountries(boolean arrival, LocalDate date, boolean tryAgain) {
        if (shouldGetAccessToken()) {
            getAuthorisation();
        }
        LocalDateTime from = date.atStartOfDay();
        LocalDateTime to = from.plusDays(1).minusNanos(1);
        String url = UriComponentsBuilder.fromUriString("https://opensky-network.org/api/flights")
                .path("/" + (arrival ? "arrival" : "departure"))
                .queryParam("airport", "CYOW")
                .queryParam("begin", getEpochTime(from))
                .queryParam("end", getEpochTime(to))
                .build()
                .toUriString();
        return restClient.get().uri(url).header("Authorization", "Bearer " + accessToken).exchange((request, response) -> {
            if (response.getStatusCode().value() == HttpStatus.UNAUTHORIZED.value() && tryAgain) {
                getAuthorisation();
                return getCountries(arrival, date, false);
            } else if (response.getStatusCode().isError()) {
                throw new RuntimeException(response.getStatusCode().value() + " " + response.getStatusText());
            }
            Country[] countries = response.bodyTo(Country[].class);
            return Arrays.stream(countries).map(Country::getEstArrivalAirport).map(ICAOCodes::getCountry).collect(Collectors.toSet());
        });
    }

    private Long getEpochTime(LocalDateTime time) {
        if (time == null) {
            return null;
        }
        return time.toEpochSecond(ZoneId.systemDefault().getRules().getOffset(time));
    }

    private void setAccessToken(AuthorisationResponse response) {
        accessToken = response.getAccess_token();
        expiryTime = LocalDateTime.now().plusSeconds(response.getExpires_in() != null ? response.getExpires_in() : 0);
    }

    private static class AuthorisationResponse {
        private String access_token;
        private Integer expires_in;

        public String getAccess_token() {
            return access_token;
        }

        public void setAccess_token(String access_token) {
            this.access_token = access_token;
        }

        public Integer getExpires_in() {
            return expires_in;
        }

        public void setExpires_in(Integer expires_in) {
            this.expires_in = expires_in;
        }
    }

    private static class Country {
        private String estArrivalAirport;

        public String getEstArrivalAirport() {
            return estArrivalAirport;
        }

        public void setEstArrivalAirport(String estArrivalAirport) {
            this.estArrivalAirport = estArrivalAirport;
        }
    }

    private boolean shouldGetAccessToken() {
        if (expiryTime == null) {
            return true;
        }
        return LocalDateTime.now().isAfter(expiryTime);
    }
}
