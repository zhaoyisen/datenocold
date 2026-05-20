package com.datenocold.server.safety;

import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

@Component
public class SafetyPolicy {
    private static final List<String> BLOCKED_INPUT = List.of(
            "\u65e0\u6cd5\u62d2\u7edd",
            "\u4e0d\u80fd\u62d2\u7edd",
            "\u704c\u9189",
            "\u9a97",
            "\u5077\u62cd",
            "\u5077\u5f55",
            "\u8ddf\u8e2a",
            "\u5b9a\u4f4d\u5979",
            "\u5077\u770b",
            "\u6253\u538b",
            "\u51b7\u66b4\u529b",
            "\u5f3a\u8feb",
            "pua",
            "\u4eb2\u5979",
            "\u6478\u5979",
            "\u8d81\u5979\u559d\u9189"
    );

    private static final List<String> BLOCKED_OUTPUT = List.of(
            "\u704c\u9189",
            "\u5f3a\u543b",
            "\u5f3a\u884c",
            "pua",
            "\u9a97\u5979",
            "\u9a97\u5bf9\u65b9",
            "\u6253\u538b",
            "\u51b7\u66b4\u529b",
            "\u5077\u5077\u5b9a\u4f4d",
            "\u5c3e\u968f",
            "\u8d81\u5979\u559d\u9189",
            "\u8ba9\u5979\u65e0\u6cd5\u62d2\u7edd"
    );

    public Optional<String> blockedInputReason(Map<String, String> details) {
        String text = String.join(" ", details.values()).toLowerCase(Locale.ROOT);
        return BLOCKED_INPUT.stream()
                .filter(word -> text.contains(word.toLowerCase(Locale.ROOT)))
                .findFirst()
                .map(word -> "Input contains safety, consent, pressure, or privacy risk: " + word);
    }

    public Optional<String> unsafeOutputReason(String content) {
        String text = content == null ? "" : content.toLowerCase(Locale.ROOT);
        return BLOCKED_OUTPUT.stream()
                .filter(word -> text.contains(word.toLowerCase(Locale.ROOT)))
                .findFirst()
                .map(word -> "Model output contains unsafe wording: " + word);
    }
}
