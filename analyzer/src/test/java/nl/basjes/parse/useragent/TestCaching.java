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

import nl.basjes.parse.useragent.AbstractUserAgentAnalyzer.CacheInstantiator;
import nl.basjes.parse.useragent.AbstractUserAgentAnalyzer.ClientHintsCacheInstantiator;
import nl.basjes.parse.useragent.UserAgent.ImmutableUserAgent;
import nl.basjes.parse.useragent.UserAgent.MutableUserAgent;
import org.apache.commons.collections4.map.LRUMap;
import org.apache.commons.lang3.reflect.FieldUtils;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;
import org.junit.jupiter.api.Test;

import java.io.Serializable;
import java.util.Collections;
import java.util.Map;

import static nl.basjes.parse.useragent.UserAgent.DEVICE_CLASS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

class TestCaching {

    private static final Logger LOG = LogManager.getLogger(TestCaching.class);

    private static final String USER_AGENT = "Mozilla/5.0 (Linux; Android 8.1.0; Pixel Build/OPM4.171019.021.D1) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/61.0.3163.98 Mobile Safari/537.36";

    @Test
    void testSettingCaching() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCache(42)
            .hideMatcherLoadStats()
            .withField("AgentUuid")
            .showMinimalVersion()
            .build();

        assertEquals(42, uaa.getCacheSize());

        uaa.disableCaching();
        assertEquals(0, uaa.getCacheSize());

        uaa.setCacheSize(42);
        assertEquals(42, uaa.getCacheSize());

        uaa.clearCache();
    }

    @Test
    void testSettingNoCaching() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withoutCache()
            .withoutClientHintsCache()
            .hideMatcherLoadStats()
            .withField("AgentUuid")
            .showMinimalVersion()
            .build();

        assertEquals(0, uaa.getCacheSize());

        uaa.setCacheSize(42);
        assertEquals(42, uaa.getCacheSize());

        uaa.disableCaching();
        assertEquals(0, uaa.getCacheSize());
    }

    @Test
    void testCache() throws IllegalAccessException {
        String uuid = "11111111-2222-3333-4444-555555555555";
        String fieldName = "AgentUuid";

        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCache(1)
            .hideMatcherLoadStats()
            .withField(fieldName)
            .showMinimalVersion()
            .build();

        String cacheKey = uaa.computeCacheKey(uuid);

        assertEquals(1, uaa.getCacheSize());

        UserAgent agent1 = uaa.parse(uuid);
        assertEquals(uuid, agent1.get(fieldName).getValue());
        assertEquals(agent1, getCache(uaa).get(cacheKey));

        UserAgent agent2 = uaa.parse(uuid);
        assertEquals(uuid, agent2.get(fieldName).getValue());
        assertEquals(agent2, getCache(uaa).get(cacheKey));

        assertSame(agent1, agent2);

        uaa.disableCaching();
        assertEquals(0, uaa.getCacheSize());

        UserAgent agent3 = uaa.parse(uuid);
        assertEquals(uuid, agent3.get(fieldName).getValue());
        assertNull(getCache(uaa));

        assertNotSame(agent1, agent3);
        assertNotSame(agent2, agent3);
    }

    private Map<?, ?> getCache(UserAgentAnalyzer uaa) throws IllegalAccessException {
        Map<?, ?> actualCache = null;
        Object rawParseCache = FieldUtils.readField(uaa, "parseCache", true);
        if (rawParseCache instanceof Map<?, ?>) {
            actualCache = (Map<?, ?>) rawParseCache;
        }
        return actualCache;
    }


    private void assertUserAgentCacheKeyVariations(UserAgentAnalyzer analyzer, String userAgentString) {
        // Using the String method
        String cacheKey = analyzer.computeCacheKey(userAgentString);

        // Using the UserAgent method
        MutableUserAgent userAgent1 = new MutableUserAgent(userAgentString);
        String cacheKey1 = analyzer.computeCacheKey(userAgent1);

        assertEquals(cacheKey, cacheKey1, "Cachekey 1 should MATCH");

        // Using the UserAgent method with UNUSED header
        MutableUserAgent userAgent2 = new MutableUserAgent(userAgentString);
        userAgent2.addHeader("Unused-Header", "Something");
        String cacheKey2 = analyzer.computeCacheKey(userAgent2);

        assertEquals(cacheKey, cacheKey2, "Cachekey 2 should MATCH");

        // Using the UserAgent method with USED header
        MutableUserAgent userAgent3 = new MutableUserAgent(userAgentString);
        userAgent3.addHeader("Sec-CH-UA-Mobile", "?1");
        String cacheKey3 = analyzer.computeCacheKey(userAgent3);

        assertNotEquals(cacheKey, cacheKey3, "Cachekey 3 should MISMATCH");

        LOG.info("Caching keys for: \"{}\"", userAgentString);
        LOG.info("- String        : \"{}\"", cacheKey);
        LOG.info("- UserAgent     : \"{}\"", cacheKey1);
        LOG.info("- Bad Header    : \"{}\"", cacheKey2);
        LOG.info("- Good Header   : \"{}\"", cacheKey3);
        LOG.info("");
    }

    @Test
    void parseNullMutableUserAgentDoesNotThrowWithCacheEnabled() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCache(10)
            .hideMatcherLoadStats()
            .build();

        UserAgent fromString = uaa.parse((String) null);
        UserAgent fromMutable = uaa.parse((MutableUserAgent) null);
        assertEquals(fromString, fromMutable);

        UserAgent fromMutableAgain = uaa.parse((MutableUserAgent) null);
        assertEquals(fromString, fromMutableAgain);
    }

    @Test
    void testStringAndHeaderCacheKeys() {
        UserAgentAnalyzer analyzer = UserAgentAnalyzer.newBuilder().withFields(DEVICE_CLASS).build();

        // Normal
        assertUserAgentCacheKeyVariations(analyzer, USER_AGENT);

        // Empty
        assertUserAgentCacheKeyVariations(analyzer, "");

        // Null
        assertUserAgentCacheKeyVariations(analyzer, null);

        // Null and Empty are different
        assertNotEquals(analyzer.computeCacheKey(""), analyzer.computeCacheKey((String)null));
    }

    @Test
    void testResultFromCacheMustBeIdentical() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .showMinimalVersion()
            .hideMatcherLoadStats()
            .withCache(10)
            .withClientHintsCache(10)
            .build();

        // First time
        UserAgent agent1 = uaa.parse(USER_AGENT);

        // Should come from cache
        UserAgent agent2 = uaa.parse(USER_AGENT);

        // Both should be the same
        assertSame(agent1, agent2);
    }

    @Test
    void testResultFromCacheMustBeIdenticalCustomClass() {

        class LRUMapCacheInstantiator implements CacheInstantiator {
            @Override
            public Map<String, UserAgent.ImmutableUserAgent> instantiateCache(int cacheSize) {
                return Collections.synchronizedMap(new LRUMap<>(cacheSize));
            }
        }
        class LRUMapClientHintsCacheInstantiator<T extends Serializable> implements ClientHintsCacheInstantiator<T> {
            public Map<String, T> instantiateCache(int cacheSize) {
                return Collections.synchronizedMap(new LRUMap<>(cacheSize));
            }
        }

        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .showMinimalVersion()
            .hideMatcherLoadStats()
            .withCache(10)
            .withClientHintsCache(10)
            .build();

        uaa.setCacheInstantiator(new LRUMapCacheInstantiator());
        uaa.setClientHintsCacheInstantiator(new LRUMapClientHintsCacheInstantiator<>());

        // First time
        UserAgent agent1 = uaa.parse(USER_AGENT);

        // Should come from cache
        UserAgent agent2 = uaa.parse(USER_AGENT);

        // Both should be the same
        assertSame(agent1, agent2);
    }

    @Test
    void testCustomCacheImplementationInline() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCacheInstantiator(
                new CacheInstantiator() {
                    @Override
                    public Map<String, ImmutableUserAgent> instantiateCache(int cacheSize) {
                        // The Map MUST be synchronized
                        return Collections.synchronizedMap(
                            new LRUMap<>(cacheSize) {
                                @Override
                                public ImmutableUserAgent get(Object key) {
                                    LOG.info("Did a GET on {}", key);
                                    return super.get(key);
                                }

                                @Override
                                public ImmutableUserAgent put(String key, ImmutableUserAgent value) {
                                    LOG.info("Did a PUT on {}", key);
                                    return super.put(key, value);
                                }
                            }
                        );
                    }
                }
            )
            .withClientHintsCache(10)

            .withClientHintCacheInstantiator(
                new ClientHintsCacheInstantiator<Serializable>() {
                    @Override
                    public Map<String, Serializable> instantiateCache(int cacheSize) {
                        // The Map implementation MUST be threadsafe/synchronized
                        return Collections.synchronizedMap(
                            new LRUMap<String, Serializable>(cacheSize) {
                                @Override
                                public Serializable get(Object key) {
                                    LOG.info("Did a GET on {}", key);
                                    return super.get(key);
                                }

                                @Override
                                public Serializable put(String key, Serializable value) {
                                    LOG.info("Did a PUT on {}", key);
                                    return super.put(key, value);
                                }
                            }
                        );
                    }
                }
            )
            .hideMatcherLoadStats()
            .build();

        // First time
        UserAgent agent1 = uaa.parse(USER_AGENT);

        // Should come from cache
        UserAgent agent2 = uaa.parse(USER_AGENT);

        // Both should be the same
        assertSame(agent1, agent2);

        uaa.clearCache();

        // Should come from cache
        UserAgent agent3 = uaa.parse(USER_AGENT);

        // Both should NOT be the same but equal
        assertNotSame(agent1, agent3);
        assertEquals(agent1, agent3);

    }

    @Test
    void testCustomCacheImplementationInlineLambda() {
        String userAgent = "Mozilla/5.0 (Linux; Android 8.1.0; Pixel Build/OPM4.171019.021.D1) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/61.0.3163.98 Mobile Safari/537.36";
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCacheInstantiator(
                (CacheInstantiator) size ->
                    Collections.synchronizedMap(new LRUMap<>(size)))
            .withClientHintCacheInstantiator(
                (ClientHintsCacheInstantiator<?>) size ->
                    Collections.synchronizedMap(new LRUMap<>(size)))
            .withCache(10)
            .withClientHintsCache(10)
            .hideMatcherLoadStats()
            .build();

        // First time
        UserAgent agent1 = uaa.parse(userAgent);

        // Should come from cache
        UserAgent agent2 = uaa.parse(userAgent);

        // Both should be the same
        assertEquals(agent1, agent2);
    }

    private static final class TestingCacheInstantiator implements CacheInstantiator {
        @Override
        public Map<String, ImmutableUserAgent> instantiateCache(int cacheSize) {
            return Collections.synchronizedMap(
                new LRUMap<String, ImmutableUserAgent>(cacheSize) {
                    @Override
                    public ImmutableUserAgent get(Object key) {
                        LOG.info("Did a GET on {}", key);
                        return super.get(key);
                    }

                    @Override
                    public ImmutableUserAgent put(String key, ImmutableUserAgent value) {
                        LOG.info("Did a PUT on {}", key);
                        return super.put(key, value);
                    }
                }
            );
        }
    }

    @Test
    void testCustomCacheImplementationClass() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCacheInstantiator(new TestingCacheInstantiator())
            .withCache(10)
            .hideMatcherLoadStats()
            .build();

        // First time
        UserAgent agent1 = uaa.parse(USER_AGENT);

        // Should come from cache
        UserAgent agent2 = uaa.parse(USER_AGENT);

        // Both should be the same
        assertEquals(agent1, agent2);
    }

    @Test
    void cacheIgnoredUnrelatedRequestHeaders() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCacheInstantiator(new TestingCacheInstantiator())
            .withCache(10)
            .hideMatcherLoadStats()
            .build();

        // First time
        UserAgent agent1 = uaa.parse(USER_AGENT);

        // Second should come from cache
        UserAgent agent2 = uaa.parse(Map.of(
            "uSeR-AgEnT", USER_AGENT,
            "Unrelated", "Request Header"
        ));

        assertSame(agent1, agent2, "These should have come from the cache");
    }

    @Test
    void cacheIgnoredUnrelatedRequestHeadersWithExtraHeader() {
        UserAgentAnalyzer uaa = UserAgentAnalyzer
            .newBuilder()
            .withCacheInstantiator(new TestingCacheInstantiator())
            .withCache(10)
            .hideMatcherLoadStats()
            .build();

        // First time
        UserAgent agent1 = uaa.parse(Map.of(
            "User-Agent",       USER_AGENT,
            "Sec-CH-UA-Arch",   "AMD64"
        ));

        // Second should come from cache (messing with request header name case and an extra unsupported header)
        UserAgent agent2 = uaa.parse(Map.of(
            "uSeR-AgEnT",       USER_AGENT,
            "sEc-cH-uA-aRcH",   "AMD64",
            "Unrelated", "Request Header"
        ));

        assertSame(agent1, agent2, "These should have come from the cache");
    }

}
