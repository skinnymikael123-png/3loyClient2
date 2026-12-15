package com.loy.client;

/**
 * Адрес сервера статистики, например "https://moya-panel.onrender.com" (без слэша в конце).
 * Пусто: статистика полностью выключена, мод ничего никуда не отправляет, вопрос о согласии не показывается.
 */
public final class TelemetryConfig {
    private TelemetryConfig() {}

    public static final String ENDPOINT = "";
}
