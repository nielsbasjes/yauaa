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

import nl.basjes.parse.useragent.AbstractUserAgentAnalyzerDirect.HeaderSpecification;
import nl.basjes.parse.useragent.extraheaders.ParsedExtraHeaders;
import org.jspecify.annotations.NonNull;

import java.util.Map;

public class ParseSecChUaPlatformVersion implements HeaderParser {

    public static final String HEADER_FIELD       = "Sec-CH-UA-Platform-Version";
    public static final String HEADER_SPEC_URL    = "https://wicg.github.io/ua-client-hints/#sec-ch-ua-platform-version";
    public static final String HEADER_SPEC        = "The Sec-CH-UA-Platform-Version request header field gives a server information about the platform version on which a given user agent is executing.";
    public static final String FIELD_NAME         = "secChUaPlatformVersion";

    //   From https://wicg.github.io/ua-client-hints/#http-ua-hints
    //
    //   3.9. The 'Sec-CH-UA-Platform-Version' Header Field
    //   The Sec-CH-UA-Platform-Version request header field gives a server information about the platform version
    //   on which a given user agent is executing. It is a Structured Header whose value MUST be a string [RFC8941].
    //
    //   ...
    //
    //   The header’s ABNF is:
    //
    //   Sec-CH-UA-Platform-Version = sf-string

    @NonNull
    @Override
    public ParsedExtraHeaders parse(@NonNull Map<String, String> requestHeaders, @NonNull ParsedExtraHeaders extraHeaders, @NonNull String headerName) {
        String input = requestHeaders.get(headerName);
        String value = parseSfString(input);
        if (value != null && !value.isEmpty()) {
            extraHeaders.setPlatformVersion(value);
        }
        return extraHeaders;
    }

    @NonNull
    @Override
    public String inputField() {
        return HEADER_FIELD;
    }

    public static HeaderSpecification getHeaderSpecification() {
        return new HeaderSpecification(HEADER_FIELD, HEADER_SPEC_URL, HEADER_SPEC, FIELD_NAME);
    }

}
