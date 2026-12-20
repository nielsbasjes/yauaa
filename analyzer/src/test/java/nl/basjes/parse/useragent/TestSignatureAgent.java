/*
 * Yet Another UserAgent Analyzer
 * Copyright (C) 2013-2026 Niels Basjes
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * https://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package nl.basjes.parse.useragent;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;

class TestSignatureAgent {
    private static final String CHROME = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36";
    private static final String CHATGPT = "\"https://chatgpt.com\"";

    @Test
    void separateClaimsInCache() {
        UserAgentAnalyzer analyzer = UserAgentAnalyzer.newBuilder().withCache(10).build();
        assertEquals("signatureAgent", analyzer.getAllSupportedHeaders().get("Signature-Agent").getFieldName());
        assertFalse(analyzer.supportedClientHintHeaders().contains("Signature-Agent"));
        assertEquals("Chrome", analyzer.parse(CHROME).getValue("AgentName"));
        UserAgent chat = analyzer.parse(Map.of("User-Agent", CHROME, "signature-agent", CHATGPT));
        assertEquals("AI Agent", chat.getValue("AgentClass"));
        assertEquals("ChatGPT Agent", chat.getValue("AgentName"));
        assertEquals("Robot", chat.getValue("DeviceClass"));
        assertEquals("Openai", chat.getValue("DeviceBrand"));
        assertEquals("ChatGPT Agent ??", chat.getValue("AgentNameVersionMajor"));
        assertSame(chat, analyzer.parse(Map.of("User-Agent", CHROME, "Signature-Agent", CHATGPT,
            "Signature", "different", "Signature-Input", "different")));
        UserAgent google = analyzer.parse(Map.of("User-Agent", CHROME, "Signature-Agent", "g=\"https://agent.bot.goog\""));
        assertEquals("Robot", google.getValue("AgentClass"));
        assertEquals("Google Agent", google.getValue("AgentName"));
        assertEquals("Chrome", analyzer.parse(Map.of("User-Agent", CHROME, "Accept", "*/*")).getValue("AgentName"));
    }

    @Test
    void rejectedClaimsShareTheSameCacheEntry() {
        Analyzer analyzer = UserAgentAnalyzer.newBuilder().withCache(10).build();
        String atLimit = "a".repeat(256 - CHATGPT.length() - 1) + "=" + CHATGPT;
        Map<String, String> headers = new HashMap<>();
        headers.put("User-Agent", CHROME);
        headers.put("Signature-Agent", atLimit);
        assertEquals("ChatGPT Agent", analyzer.parse(headers).getValue("AgentName"));

        headers.put("Signature-Agent", "a" + atLimit);
        UserAgent browser = analyzer.parse(headers);
        assertEquals("Chrome", browser.getValue("AgentName"));
        headers.put("Signature-Agent", "\"https://unknown.example\"");
        assertSame(browser, analyzer.parse(headers));
        headers.put("Signature-Agent", null);
        assertSame(browser, analyzer.parse(headers));
    }

    @Test
    void incompleteLookupEntryLeavesBrowserUnchanged() {
        Analyzer analyzer = UserAgentAnalyzerDirect.newBuilder()
            .addYamlRule("""
                config:
                - lookup:
                    name: 'SignatureAgents'
                    map:
                      'https://agent.example': 'Example|AI Agent'
                """)
            .build();
        UserAgent agent = analyzer.parse(Map.of("User-Agent", CHROME, "Signature-Agent", "\"https://agent.example\""));
        assertEquals("Chrome", agent.getValue("AgentName"));
        assertEquals("Desktop", agent.getValue("DeviceClass"));
    }

    @Test
    void onlySingleKnownOriginsOnBrowsers() {
        Analyzer analyzer = UserAgentAnalyzerDirect.newBuilder().build();
        for (String claim : new String[]{"\"https://unknown.example\"", "\"https://chatgpt.com.example\"",
            "\"https://chatgpt.com/path\"", "https://chatgpt.com", CHATGPT + ", \"https://you.com\""}) {
            assertEquals("Chrome", analyzer.parse(Map.of("User-Agent", CHROME, "Signature-Agent", claim)).getValue("AgentName"), claim);
        }
        UserAgent agent = analyzer.parse(Map.of("User-Agent", CHROME, "Signature-Agent", CHATGPT,
            "Sec-CH-UA", "\"Chromium\";v=\"138\", \"Google Chrome\";v=\"138\""));
        assertEquals("ChatGPT Agent ??", agent.getValue("AgentNameVersion"));
        assertEquals("??", agent.getValue("AgentVersion"));
        assertEquals("Googlebot", analyzer.parse(Map.of("User-Agent", "Googlebot/2.1 (+http://www.google.com/bot.html)",
            "Signature-Agent", CHATGPT)).getValue("AgentName"));
    }

    @Test
    void singleRequestedField() {
        Analyzer analyzer = UserAgentAnalyzer.newBuilder().withField("AgentName").build();
        assertEquals("DuckAssistBot", analyzer.parse(Map.of("User-Agent", CHROME,
            "Signature-Agent", "\"https://assistbot.duckduckgo.com\"")).getValue("AgentName"));
    }
}
