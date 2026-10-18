package com.otacon21.blueboundary;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.TreeMap;

import org.junit.jupiter.api.Test;

import com.google.gson.Gson;

/** Todas las traducciones deben tener las mismas claves y los mismos huecos %s que el inglés. */
class LangTest {
    @SuppressWarnings("unchecked")
    private static Map<String, String> load(String code) throws Exception {
        try (var in = LangTest.class.getResourceAsStream("/assets/blue_boundary/lang/" + code + ".json")) {
            assertNotNull(in, "falta el archivo " + code + ".json");
            return new TreeMap<>(new Gson().fromJson(new InputStreamReader(in, StandardCharsets.UTF_8), Map.class));
        }
    }

    private static long placeholders(String s) {
        return s.chars().filter(c -> c == '%').count();
    }

    @Test
    void everyLanguageMatchesEnglish() throws Exception {
        Map<String, String> en = load("en_us");
        for (String code : new String[] {"es_es", "es_ve"}) {
            Map<String, String> other = load(code);
            assertEquals(en.keySet(), other.keySet(), "claves distintas en " + code);
            other.forEach((k, v) -> {
                assertFalse(v.isBlank(), code + ": vacío " + k);
                assertEquals(placeholders(en.get(k)), placeholders(v), code + ": huecos distintos en " + k);
            });
        }
    }
}
