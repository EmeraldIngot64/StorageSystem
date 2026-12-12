package com.emeraldingot.storagesystem.util;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;

public class LocaleUtil {
    public static void getLocalizedName(String translationKey, String locale) {

    }

    private static final String FALLBACK_LOCALE = "en_us";

    private static Path pathFor(String locale) {
        return Paths.get(ControllerFileManager.getInstance().getLangFolder().toString(), locale + ".json");
    }

    // Baixa o arquivo de idioma se ainda não existe; devolve null se não conseguir (sem lançar exceção)
    private static Path download(String locale) {
        Path path = pathFor(locale);
        if (path.toFile().exists()) {
            return path;
        }
        try {
            String url = String.format("https://raw.githubusercontent.com/InventivetalentDev/minecraft-assets/refs/heads/26.2/assets/minecraft/lang/%s.json", locale);
            HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(5)).build();
            HttpRequest httpRequest = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .timeout(Duration.ofSeconds(10))
                    .GET()
                    .build();

            HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200 || !response.body().stripLeading().startsWith("{")) {
                return null;
            }
            Files.writeString(path, response.body(), StandardCharsets.UTF_8);
            return path;
        } catch (Exception e) {
            return null;
        }
    }

    // Arquivo de idioma do jogador; se o idioma não puder ser obtido usa en_us. Pode devolver null.
    public static Path getLangFile(String locale) {
        Path path = download(locale);
        if (path == null && !FALLBACK_LOCALE.equals(locale)) {
            path = download(FALLBACK_LOCALE);
        }
        return path;
    }
}
