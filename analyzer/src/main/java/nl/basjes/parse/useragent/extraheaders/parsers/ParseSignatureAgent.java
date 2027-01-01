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

package nl.basjes.parse.useragent.extraheaders.parsers;

import com.esotericsoftware.kryo.Kryo;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;
import nl.basjes.collections.PrefixMap;
import nl.basjes.collections.prefixmap.StringPrefixMap;
import nl.basjes.parse.useragent.AbstractUserAgentAnalyzerDirect.HeaderSpecification;
import nl.basjes.parse.useragent.AgentField;
import nl.basjes.parse.useragent.AgentField.MutableAgentField;
import nl.basjes.parse.useragent.UserAgent.MutableUserAgent;
import nl.basjes.parse.useragent.analyze.InvalidParserConfigurationException;
import nl.basjes.parse.useragent.config.AnalyzerConfig;
import nl.basjes.parse.useragent.extraheaders.ParsedExtraHeaders;
import org.jspecify.annotations.NonNull;

import java.io.Serializable;
import java.util.Collections;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static nl.basjes.parse.useragent.UserAgent.AGENT_CLASS;
import static nl.basjes.parse.useragent.UserAgent.AGENT_NAME;
import static nl.basjes.parse.useragent.UserAgent.AGENT_NAME_VERSION;
import static nl.basjes.parse.useragent.UserAgent.AGENT_NAME_VERSION_MAJOR;
import static nl.basjes.parse.useragent.UserAgent.AGENT_VERSION;
import static nl.basjes.parse.useragent.UserAgent.AGENT_VERSION_MAJOR;
import static nl.basjes.parse.useragent.UserAgent.DEVICE_BRAND;
import static nl.basjes.parse.useragent.UserAgent.DEVICE_CLASS;
import static nl.basjes.parse.useragent.UserAgent.DEVICE_NAME;
import static nl.basjes.parse.useragent.UserAgent.LAYOUT_ENGINE_CLASS;
import static nl.basjes.parse.useragent.UserAgent.LAYOUT_ENGINE_NAME;
import static nl.basjes.parse.useragent.UserAgent.LAYOUT_ENGINE_VERSION;

public final class ParseSignatureAgent implements HeaderParser {

    public static final String HEADER_FIELD     = "Signature-Agent";
    public static final String HEADER_SPEC_URL  = "https://datatracker.ietf.org/doc/draft-ietf-webbotauth-httpsig-protocol/";
    public static final String HEADER_SPEC      = "The claimed signing agent. Yauaa does not verify signatures.";
    public static final String FIELD_NAME       = "signatureAgent";


    @AllArgsConstructor
    @NoArgsConstructor // Needed by Kryo
    @Getter
    @Setter
    @ToString
    public static class SignatureMapping implements Serializable {
        private String brandName;
        private String agentClass;
        private String agentName;
    }

    private final Map<String, SignatureMapping> signatureMappings = new HashMap<>();

    @Override
    public void initialize(AnalyzerConfig analyzerConfig) {
        Map<String, String> rawMappings = analyzerConfig.getLookups().getOrDefault("SignatureAgents", Collections.emptyMap());
        for (Map.Entry<String, String> stringSignatureMappingEntry : rawMappings.entrySet()) {
            String stringSignatureMappingValue = stringSignatureMappingEntry.getValue();
            String[] fields = stringSignatureMappingValue.split("\\|");
            if (fields.length != 3) {
                throw new InvalidParserConfigurationException("The SignatureAgents lookup contains the invalid entry: >>>" + stringSignatureMappingValue + "<<<");
            }
            String brandName    = fields[0].trim();
            String agentClass   = fields[1].trim();
            String agentName    = fields[2].trim();
            signatureMappings.put(
                stringSignatureMappingEntry.getKey().toLowerCase(Locale.ROOT),
                new SignatureMapping(brandName, agentClass, agentName)
            );
        }
    }

    // A single quoted origin, optionally preceded by its signature label.
    private static final Pattern SIGNATURE_AGENT = Pattern.compile(
            "[ \\t]*(?:[a-z*][a-z0-9_.*-]*=)?\"(https://[A-Za-z0-9./-]+)\"[ \\t]*|(https://[A-Za-z0-9./-]+)");

    @NonNull
    @Override
    public ParsedExtraHeaders parse(@NonNull Map<String, String> requestHeaders, @NonNull ParsedExtraHeaders extraHeaders, @NonNull String headerName) {
        String input = requestHeaders.get(headerName);
        if (input != null && input.length() < 256) {
            Matcher match = SIGNATURE_AGENT.matcher(input);
            if (match.matches()) {
                String signatureAgentUri = match.group(1);
                if (signatureAgentUri == null) {
                    signatureAgentUri = match.group(2);
                }
                if (signatureAgentUri != null) {
                    signatureAgentUri = signatureAgentUri.toLowerCase(Locale.ROOT);
                    extraHeaders.setSignatureAgentUri(signatureAgentUri);
                    // We store the mapping here so the improveUsingRobotSignature can be static
                    extraHeaders.setSignatureMapping(signatureMappings.get(signatureAgentUri));
                }
            }
        }
        return extraHeaders;
    }

    private static final PrefixMap<Boolean> OVERRIDE_LAYOUT_ENGINE = new StringPrefixMap<>(false);
    static {
//        OVERRIDE_LAYOUT_ENGINE.put("Unknown", Boolean.TRUE);
        OVERRIDE_LAYOUT_ENGINE.put("Mozilla", Boolean.TRUE);
    }

    private static boolean mustOverrideLayoutEngine(AgentField layoutEngineField) {
        Boolean match = OVERRIDE_LAYOUT_ENGINE.getLongestMatch(layoutEngineField.getValue());
        return match != null && match; // null or False -> False ; True -> True
    }

    public static void improveUsingRobotSignature(MutableUserAgent userAgent, ParsedExtraHeaders parsedExtraHeaders) {
        String signatureAgentUri = parsedExtraHeaders.getSignatureAgentUri();
        if (signatureAgentUri == null) {
            // Only continue if a Signature-Agent header with a sensible value was present.
            return;
        }

        long confidence = userAgent.getConfidence(DEVICE_CLASS) + 1;
        // Has any Signature means it is a Robot
        userAgent.setForced(DEVICE_CLASS, "Robot", confidence);

        // Is it any of the known Agents?
        SignatureMapping signatureMapping = parsedExtraHeaders.getSignatureMapping();
        String currentAgentName = userAgent.getValue(AGENT_NAME);
        if (signatureMapping != null) {
            userAgent.setForced(DEVICE_BRAND,           signatureMapping.brandName,         confidence);
            userAgent.setForced(DEVICE_NAME,            signatureMapping.agentName,         confidence);
            userAgent.setForced(LAYOUT_ENGINE_CLASS,    signatureMapping.agentClass,        confidence);
            userAgent.setForced(LAYOUT_ENGINE_NAME,     signatureMapping.agentName,         confidence);
            userAgent.setForced(AGENT_CLASS,            signatureMapping.agentClass,        confidence);

            // If we keep the AgentName we assume the AgentVersion is valid
            // If we are actually changing the AgentName we assume the AgentVersion is not valid
            if (signatureMapping.agentName.equalsIgnoreCase(currentAgentName)) {
                // We assume the Agent Version is good.
                userAgent.setForced(LAYOUT_ENGINE_VERSION, userAgent.getValue(AGENT_VERSION), confidence);
            } else {
                // The Agent Version belongs to the browser, not the agent operating it.
                userAgent.get(AGENT_VERSION).reset();
                userAgent.get(AGENT_VERSION_MAJOR).reset();
                userAgent.get(AGENT_NAME_VERSION).reset();
                userAgent.get(AGENT_NAME_VERSION_MAJOR).reset();
            }

            // Setting it to ensure the confidence is correct
            userAgent.setForced(AGENT_NAME, signatureMapping.agentName, confidence);

            return;
        }

        // Not a known Agent.
        userAgent.setForced(LAYOUT_ENGINE_CLASS, "Robot", confidence);
        MutableAgentField layoutEngineName = userAgent.get(LAYOUT_ENGINE_NAME);
        if (layoutEngineName.getConfidence() <= 0 ||
            mustOverrideLayoutEngine(layoutEngineName)) {
            userAgent.setForced(LAYOUT_ENGINE_NAME, currentAgentName,     confidence);
            userAgent.setForced(LAYOUT_ENGINE_VERSION,  userAgent.getValue(AGENT_VERSION),  confidence);
        }
    }

    @NonNull
    @Override
    public String inputField() {
        return HEADER_FIELD;
    }

    public static HeaderSpecification getHeaderSpecification() {
        return new HeaderSpecification(HEADER_FIELD, HEADER_SPEC_URL, HEADER_SPEC, FIELD_NAME);
    }

    /**
     * This is used to configure the provided Kryo instance if Kryo serialization is desired.
     * The expected type here is Object because otherwise the Kryo library becomes
     * a mandatory dependency on any project that uses Yauaa.
     *
     * @param kryoInstance The instance of com.esotericsoftware.kryo.Kryo that needs to be configured.
     */
    public static void configureKryo(Object kryoInstance) {
        Kryo kryo = (Kryo) kryoInstance;
        kryo.register(ParseSignatureAgent.class);
        kryo.register(SignatureMapping.class);
    }
}
