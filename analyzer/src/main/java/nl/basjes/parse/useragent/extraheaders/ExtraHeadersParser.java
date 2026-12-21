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

import com.esotericsoftware.kryo.Kryo;
import nl.basjes.parse.useragent.AbstractUserAgentAnalyzer.ClientHintsCacheInstantiator;
import nl.basjes.parse.useragent.cache.DefaultClientHintsCacheInstantiator;
import nl.basjes.parse.useragent.config.AnalyzerConfig;
import nl.basjes.parse.useragent.extraheaders.parsers.BrandListParser;
import nl.basjes.parse.useragent.extraheaders.parsers.HeaderParser;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUa;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaArch;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaBitness;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaFormFactors;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaFullVersion;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaFullVersionList;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaMobile;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaModel;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaPlatform;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaPlatformVersion;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSecChUaWoW64;
import nl.basjes.parse.useragent.extraheaders.parsers.ParseSignatureAgent;
import nl.basjes.parse.useragent.utils.springframework.util.LinkedCaseInsensitiveMap;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

import java.io.Serializable;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static java.lang.Boolean.TRUE;

public class ExtraHeadersParser implements Serializable {
    public static final Logger LOG = LogManager.getFormatterLogger("ExtraHeadersParser");

    private final Map<String, HeaderParser> parsers;
    private final List<String> supportedClientHintHeaders;
    private final Map<String, Boolean> isSupportedClientHintHeader;

    private final List<String> supportedExtraHeaders;
    private final Map<String, Boolean> isSupportedExtraHeader;
    public ExtraHeadersParser() {
        parsers = new LinkedCaseInsensitiveMap<>();
        addParser(new ParseSecChUa()); // Ordering matters: this and the "Full version list" write to the same fields.
        addParser(new ParseSecChUaArch());
        addParser(new ParseSecChUaBitness());
        addParser(new ParseSecChUaFormFactors());
        addParser(new ParseSecChUaFullVersion()); // Deprecated header, may still be useful.
        addParser(new ParseSecChUaFullVersionList());
        addParser(new ParseSecChUaMobile());
        addParser(new ParseSecChUaModel());
        addParser(new ParseSecChUaPlatform());
        addParser(new ParseSecChUaPlatformVersion());

        // We can parse this, yet we do not have any use for it right now.
        addParser(new ParseSecChUaWoW64());

        supportedClientHintHeaders = parsers.values().stream().map(HeaderParser::inputField).distinct().collect(Collectors.toList());
        isSupportedClientHintHeader = new LinkedCaseInsensitiveMap<>();
        for (String header : supportedClientHintHeaders) {
            isSupportedClientHintHeader.put(header, TRUE);
        }

        addParser(new ParseSignatureAgent());

        supportedExtraHeaders = parsers.values().stream().map(HeaderParser::inputField).distinct().collect(Collectors.toList());
        isSupportedExtraHeader = new LinkedCaseInsensitiveMap<>();
        for (String header : supportedExtraHeaders) {
            isSupportedExtraHeader.put(header, TRUE);
        }
    }

    /**
     * Some of the parsers read parts of the config.
     * @param analyzerConfig The config to use to initialize the parsers
     */
    public void initialize(AnalyzerConfig analyzerConfig) {
        for (HeaderParser headerParser : parsers.values()) {
            headerParser.initialize(analyzerConfig);
        }
    }

    public List<String> supportedClientHintHeaders() {
        return supportedClientHintHeaders;
    }

    public boolean isSupportedClientHintHeader(String header) {
        return isSupportedClientHintHeader.containsKey(header);
    }

    public List<String> supportedExtraHeaders() {
        return supportedExtraHeaders;
    }

    public boolean isSupportedExtraHeader(String header) {
        return isSupportedExtraHeader.containsKey(header);
    }

    private void addParser(HeaderParser parser) {
        String field = parser.inputField();
//        if (parsers.containsKey(field)) {
//            throw new IllegalStateException("We have two parsers for the same field (" + field + "): " +
//                parsers.get(field).getClass().getSimpleName() +
//                " and " +
//                parser.getClass().getSimpleName());
//        }
        parsers.put(field, parser);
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
        kryo.register(ExtraHeadersParser.class);
        kryo.register(DefaultClientHintsCacheInstantiator.class);
        kryo.register(ParsedExtraHeaders.class);
        kryo.register(BrandListParser.class);
        kryo.register(HeaderParser.class);
        kryo.register(ParseSecChUa.class);
        kryo.register(ParseSecChUaArch.class);
        kryo.register(ParseSecChUaBitness.class);
        kryo.register(ParseSecChUaFormFactors.class);
        kryo.register(ParseSecChUaFullVersion.class);
        kryo.register(ParseSecChUaFullVersionList.class);
        kryo.register(ParseSecChUaMobile.class);
        kryo.register(ParseSecChUaModel.class);
        kryo.register(ParseSecChUaPlatform.class);
        kryo.register(ParseSecChUaPlatformVersion.class);
        kryo.register(ParseSecChUaWoW64.class);
        ParseSignatureAgent.configureKryo(kryo);
    }

    /**
     * Tries to find as much useful information from the client Headers as possible.
     * @param requestHeaders The full list of available request headers that may contain some usable Client Hints.
     * @return An instance of ClientHints. Possibly without anything in it.
     */
    public ParsedExtraHeaders parse(Map<String, String> requestHeaders) {
        ParsedExtraHeaders parsedExtraHeaders = new ParsedExtraHeaders();

        for (Map.Entry<String, String> headerEntry : requestHeaders.entrySet()) {
            String headerName = headerEntry.getKey();
            HeaderParser parser = parsers.get(headerName);
            if (parser != null) {
                parser.parse(requestHeaders, parsedExtraHeaders, headerName);
            }
        }
        return parsedExtraHeaders;
    }

    @Override
    public String toString() {
        return "ClientHintAnalyzer:" + getClass().getSimpleName();
    }

    private ClientHintsCacheInstantiator<?> clientHintsCacheInstantiator = null;
    private int clientHintsCacheSize = 1000;

    public int getCacheSize() {
        return clientHintsCacheSize;
    }

    public void setCacheSize(int newClientHintsCacheSize) {
        clearCache();
        newClientHintsCacheSize = Math.max(newClientHintsCacheSize, 0);
        this.clientHintsCacheSize = newClientHintsCacheSize;
    }

    public void setCacheInstantiator(ClientHintsCacheInstantiator<?> newClientHintsCacheInstantiator) {
        this.clientHintsCacheInstantiator = newClientHintsCacheInstantiator;
    }

    public synchronized void initializeCache() {
        if (clientHintsCacheInstantiator == null) {
            clientHintsCacheInstantiator = new DefaultClientHintsCacheInstantiator<>();
        }
        parsers.values().forEach(parser -> parser.initializeCache(clientHintsCacheInstantiator, clientHintsCacheSize));
    }

    public synchronized void clearCache() {
        parsers.values().forEach(HeaderParser::clearCache);
    }
}
