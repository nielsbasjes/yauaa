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

import nl.basjes.parse.useragent.AbstractUserAgentAnalyzerDirect.HeaderSpecification;
import nl.basjes.parse.useragent.UserAgent.MutableUserAgent;
import nl.basjes.parse.useragent.config.AnalyzerConfigHolder;

import java.util.Collections;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

import static nl.basjes.parse.useragent.UserAgent.DEVICE_CLASS;

public final class ParseSignatureAgent {

    public static final String HEADER_FIELD     = "Signature-Agent";
    public static final String HEADER_SPEC_URL  = "https://datatracker.ietf.org/doc/draft-ietf-webbotauth-httpsig-protocol/";
    public static final String HEADER_SPEC      = "The claimed signing agent. Yauaa does not verify signatures.";
    public static final String FIELD_NAME       = "signatureAgent";

    private ParseSignatureAgent() {
        // Utility class
    }

    private static final Set<String> ELIGIBLE_DEVICES = Set.of("Desktop", "Mobile", "Phone", "Tablet");

    // A single quoted origin, optionally preceded by its signature label. Ignore ambiguous lists.
    private static final Pattern SIGNATURE_AGENT = Pattern.compile(
        "[ \\t]*(?:[a-z*][a-z0-9_.*-]*=)?\"(https://[A-Za-z0-9.-]+)\"[ \\t]*");

    static String lookup(AnalyzerConfigHolder config, String header) {
        if (header == null || header.length() > 256) {
            return null;
        }
        var match = SIGNATURE_AGENT.matcher(header);
        if (!match.matches()) {
            return null;
        }
        return config.getLookups().getOrDefault("SignatureAgents", Collections.emptyMap())
            .get(match.group(1).toLowerCase(Locale.ROOT));
    }

    static void merge(AnalyzerConfigHolder config, MutableUserAgent userAgent, String header) {
        // DeviceClass is always available, even when the caller only requests AgentName.
        if (!ELIGIBLE_DEVICES.contains(userAgent.getValue(DEVICE_CLASS))) {
            return;
        }
        String identity = lookup(config, header);
        if (identity == null) {
            return;
        }
        String[] fields = identity.split("\\|", 3);
        if (fields.length != 3) {
            return;
        }
        String deviceBrand = fields[0].trim();
        String agentClass  = fields[1].trim();
        String agentName   = fields[2].trim();
        long confidence = userAgent.getConfidence(DEVICE_CLASS) + 1;
        userAgent.setForced(DEVICE_CLASS, "Robot", confidence);
        userAgent.setForced(UserAgent.DEVICE_BRAND, deviceBrand, confidence);
        userAgent.setForced(UserAgent.DEVICE_NAME, agentName, confidence);
        userAgent.setForced(UserAgent.AGENT_CLASS, agentClass, confidence);
        userAgent.setForced(UserAgent.AGENT_NAME, agentName, confidence);
        // The browser version belongs to the browser, not the agent operating it.
        userAgent.get(UserAgent.AGENT_VERSION).reset();
        userAgent.get(UserAgent.AGENT_VERSION_MAJOR).reset();
        userAgent.get(UserAgent.AGENT_NAME_VERSION).reset();
        userAgent.get(UserAgent.AGENT_NAME_VERSION_MAJOR).reset();
    }

    public static HeaderSpecification getHeaderSpecification() {
        return new HeaderSpecification(HEADER_FIELD, HEADER_SPEC_URL, HEADER_SPEC, FIELD_NAME);
    }
}
