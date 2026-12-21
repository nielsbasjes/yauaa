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

package nl.basjes.parse.useragent.extraheaders;

import nl.basjes.parse.useragent.Analyzer;
import nl.basjes.parse.useragent.UserAgent;
import nl.basjes.parse.useragent.UserAgentAnalyzer;
import nl.basjes.parse.useragent.UserAgentAnalyzerDirect;
import nl.basjes.parse.useragent.analyze.InvalidParserConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TestSignatureAgent {
    private static final String CHROME = "Mozilla/5.0 (X11; Linux x86_64) AppleWebKit/537.36 " +
        "(KHTML, like Gecko) Chrome/138.0.0.0 Safari/537.36";
    private static final String CHATGPT = "\"https://chatgpt.com\"";
    private static final String GOOGLE = "g=\"https://agent.bot.goog\"";

    @Test
    void separateClaimsInCache() {
        UserAgentAnalyzer analyzer = UserAgentAnalyzer.newBuilder().withCache(10).build();

        // Check base support
        assertEquals("signatureAgent", analyzer.getAllSupportedHeaders().get("Signature-Agent").getFieldName());
        assertFalse(analyzer.supportedClientHintHeaders().contains("Signature-Agent"));
        assertTrue(analyzer.supportedExtraHeaders().contains("Signature-Agent"));

        // Base Chrome agent results in "Chrome"
        assertEquals("Chrome", analyzer.parse(CHROME).getValue("AgentName"));

        // ChatGPT client
        UserAgent chatgpt = analyzer.parse(Map.of(
            "User-Agent",       CHROME,
            "signature-agent",  CHATGPT,
            "Signature",        "something",
            "Signature-Input",  "something"
        ));
        assertEquals("Robot",               chatgpt.getValue("DeviceClass"));
        assertEquals("Openai",              chatgpt.getValue("DeviceBrand"));
        assertEquals("AI Agent",            chatgpt.getValue("AgentClass"));
        assertEquals("ChatGPT Agent",       chatgpt.getValue("AgentName"));
        assertEquals("ChatGPT Agent ??",    chatgpt.getValue("AgentNameVersionMajor"));

        // ChatGPT client with additional headers that should be ignored in caching and thus be the same result
        assertSame(chatgpt, analyzer.parse(Map.of(
            "User-Agent",       CHROME,
            "Signature-Agent",  CHATGPT,
            "Signature",        "different",
            "Signature-Input",  "different"
        )));

        // Checking the Google chat client with the SAME User-Agent
        UserAgent google = analyzer.parse(Map.of(
            "User-Agent",       CHROME,
            "Signature-Agent",  GOOGLE
        ));
        assertEquals("Robot",           google.getValue("AgentClass"));
        assertEquals("Google Agent",    google.getValue("AgentName"));

        // The ChatGPT and Google have the same User-Agent and MUST be different
        assertNotEquals(google, chatgpt);
    }

    @Test
    void incompleteLookupEntryFailsAtStartup() {
        // Less than 3 elements
        assertThrows(InvalidParserConfigurationException.class, () ->
            UserAgentAnalyzerDirect.newBuilder()
                .addYamlRule("""
                    config:
                    - lookup:
                        name: 'SignatureAgents'
                        map:
                          'https://agent.example': 'Example|AI Agent'
                    """)
                .build()
        );

        // More than 3 elements
        assertThrows(InvalidParserConfigurationException.class, () ->
            UserAgentAnalyzerDirect.newBuilder()
                .addYamlRule("""
                    config:
                    - lookup:
                        name: 'SignatureAgents'
                        map:
                          'https://agent.example': 'Example|AI Agent|With|Extras'
                    """)
                .build()
        );
    }

    @Test
    void onlySingleKnownOriginsOnBrowsers() {
        Analyzer analyzer = UserAgentAnalyzerDirect.newBuilder().build();
        for (String claim : List.of(
            "\"https://unknown.example\"",
            "\"https://chatgpt.com.example\"",
            "\"https://chatgpt.com/path\"",
            "https://chatgpt.com",
            CHATGPT + ", \"https://you.com\""
        )) {
            assertEquals("Chrome", analyzer.parse(Map.of("User-Agent", CHROME, "Signature-Agent", claim)).getValue("AgentName"), claim);
        }

        UserAgent agent = analyzer.parse(Map.of(
            "User-Agent", CHROME,
            "Signature-Agent", CHATGPT,
            "Sec-CH-UA", "\"Chromium\";v=\"138\", \"Google Chrome\";v=\"138\""
        ));
        assertEquals("ChatGPT Agent ??",    agent.getValue("AgentNameVersion"));
        assertEquals("??",                  agent.getValue("AgentVersion"));

        assertEquals(
            "Googlebot",
            analyzer.parse(Map.of(
                "User-Agent", "Googlebot/2.1 (+http://www.google.com/bot.html)",
                "Signature-Agent", CHATGPT
            )).getValue("AgentName")
        );
    }

    @Test
    void singleRequestedField() {
        Analyzer analyzer = UserAgentAnalyzer.newBuilder().withField("AgentName").build();
        assertEquals("DuckAssistBot", analyzer.parse(Map.of("User-Agent", CHROME,
            "Signature-Agent", "\"https://assistbot.duckduckgo.com\"")).getValue("AgentName"));
    }
}
